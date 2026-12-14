package com.maloy.muzza

import android.annotation.SuppressLint
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.datastore.preferences.core.edit
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.imageLoader
import coil.request.CachePolicy
import com.maloy.innertube.YouTube
import com.metrolist.innertubex.models.YouTubeLocale
import com.maloy.kugou.KuGou
import com.maloy.muzza.constants.ContentCountryKey
import com.maloy.muzza.constants.ContentLanguageKey
import com.maloy.muzza.constants.CountryCodeToName
import com.maloy.muzza.constants.InnerTubeCookieKey
import com.maloy.muzza.constants.LanguageCodeToName
import com.maloy.muzza.constants.MaxImageCacheSizeKey
import com.maloy.muzza.constants.ProxyEnabledKey
import com.maloy.muzza.constants.ProxyPasswordKey
import com.maloy.muzza.constants.ProxyTypeKey
import com.maloy.muzza.constants.ProxyUrlKey
import com.maloy.muzza.constants.ProxyUsernameKey
import com.maloy.muzza.constants.SYSTEM_DEFAULT
import com.maloy.muzza.constants.VisitorDataKey
import com.maloy.muzza.extensions.toEnum
import com.maloy.muzza.extensions.toInetSocketAddress
import com.maloy.muzza.utils.CacheMaintenance
import com.maloy.muzza.utils.InnerTubeXPlayer
import com.maloy.muzza.utils.cipher.CipherDeobfuscator
import com.maloy.muzza.utils.dataStore
import com.maloy.muzza.utils.get
import com.maloy.muzza.utils.reportException
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okhttp3.Credentials
import timber.log.Timber
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.lang.Double.min
import java.text.SimpleDateFormat
import java.util.Date
import java.net.Authenticator
import java.net.PasswordAuthentication
import java.net.Proxy
import java.util.Locale
import com.maloy.muzza.ui.halo.haloToast

@HiltAndroidApp
class App : Application(), ImageLoaderFactory {
    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate() {
        super.onCreate()
        Timber.plant(Timber.DebugTree())
        installCrashReporter()

        // A small pass on every cold start keeps the disposable caches at a working-set size,
        // instead of only ever shrinking when someone opens Settings → Storage and clears them
        // by hand.
        GlobalScope.launch(Dispatchers.IO) { CacheMaintenance.run(this@App) }

        CipherDeobfuscator.initialize(this)

        InnerTubeXPlayer.initialize(this)

        val locale = Locale.getDefault()
        val languageTag = locale.toLanguageTag().replace("-Hant", "")
        YouTube.locale = YouTubeLocale(
            gl = dataStore[ContentCountryKey]?.takeIf { it != SYSTEM_DEFAULT }
                ?: locale.country.takeIf { it in CountryCodeToName }
                ?: "US",
            hl = dataStore[ContentLanguageKey]?.takeIf { it != SYSTEM_DEFAULT }
                ?: locale.language.takeIf { it in LanguageCodeToName }
                ?: languageTag.takeIf { it in LanguageCodeToName }
                ?: "en"
        )
        if (languageTag == "zh-TW") {
            KuGou.useTraditionalChinese = true
        }

        if (dataStore[ProxyEnabledKey] == true) {
            if (dataStore[ProxyUsernameKey] != "" || dataStore[ProxyPasswordKey] != "") {
                if (dataStore[ProxyTypeKey].toEnum(defaultValue = Proxy.Type.HTTP) == Proxy.Type.HTTP) {
                    YouTube.proxyAuth = Credentials.basic(
                        dataStore[ProxyUsernameKey] ?: "",
                        dataStore[ProxyPasswordKey] ?: ""
                    )
                } else {
                    val authenticator = object : Authenticator() {
                        override fun getPasswordAuthentication() =
                            PasswordAuthentication(
                                dataStore[ProxyUsernameKey] ?: "",
                                (dataStore[ProxyPasswordKey] ?: "").toCharArray()
                            )
                    }
                    Authenticator.setDefault(authenticator)
                }
            }
            try {
                YouTube.proxy = Proxy(
                    dataStore[ProxyTypeKey].toEnum(defaultValue = Proxy.Type.HTTP),
                    dataStore[ProxyUrlKey]!!.toInetSocketAddress()
                )
            } catch (e: Exception) {
                this.haloToast("Failed to parse proxy url.")
                reportException(e)
            }
        }

        if (dataStore[InnerTubeCookieKey] != null) {
            YouTube.useLoginForBrowse = true
        }

        GlobalScope.launch {
            dataStore.data
                .map { it[VisitorDataKey] }
                .distinctUntilChanged()
                .collect { visitorData ->
                    YouTube.visitorData = visitorData
                        ?.takeIf { it != "null" }
                        ?: YouTube.visitorData().getOrNull()?.also { newVisitorData ->
                            dataStore.edit { settings ->
                                settings[VisitorDataKey] = newVisitorData
                            }
                        } ?: YouTube.DEFAULT_VISITOR_DATA
                }
        }
        GlobalScope.launch {
            dataStore.data
                .map { it[InnerTubeCookieKey] }
                .distinctUntilChanged()
                .collect { rawCookie ->
                    val isLoggedIn: Boolean = rawCookie?.contains("SAPISID") ?: false
                    val cookie = if (isLoggedIn) rawCookie else null
                    try {
                        YouTube.cookie = cookie
                    } catch (e: Exception) {
                        Timber.e("Could not parse cookie. Clearing existing cookie. %s", e.message)
                        dataStore.edit { settings ->
                            settings[InnerTubeCookieKey] = ""
                        }
                    }
                }
        }
    }

    /**
     * A stopped app cannot say why it stopped, and this build has no log anyone here can read. The
     * trace of the last crash goes to Download/HALO-crash.txt, so it can be sent back and fixed.
     */
    private fun installCrashReporter() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { writeCrashReport(error) }
                .onFailure { Timber.w(it, "Could not write the crash report") }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun writeCrashReport(error: Throwable) {
        val trace = StringWriter().also { writer ->
            PrintWriter(writer).use { error.printStackTrace(it) }
        }.toString()
        val text = buildString {
            appendLine("HALO ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
            appendLine()
            append(trace)
        }
        val name = "HALO-crash.txt"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val uri = contentResolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
            ) ?: return
            contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
        } else {
            getExternalFilesDir(null)?.let { File(it, name).writeText(text) }
        }
    }

    /**
     * The decoded covers are the only cache that lives in RAM, and it can sit at a fixed share of
     * the heap forever. Every one of them can be re-read from the disk cache in a frame, so giving
     * the memory back when Android asks is free for the listener and keeps the feed's frames
     * stable while the app is in the background.
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Only a genuinely starving process gives up its decoded covers. The old check also
        // matched TRIM_MEMORY_UI_HIDDEN and TRIM_MEMORY_BACKGROUND, so merely leaving the app
        // emptied the cache and every cover had to be decoded from disk again on return — which
        // is exactly when a thumbnail showed up blank for a beat.
        if (level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level == ComponentCallbacks2.TRIM_MEMORY_COMPLETE
        ) {
            imageLoader.memoryCache?.clear()
        }
    }

    @SuppressLint("UsableSpace")
    override fun newImageLoader(): ImageLoader {
        val cacheSize = dataStore[MaxImageCacheSizeKey]

        return if (cacheSize == 0) {
            ImageLoader.Builder(this).crossfade(true).respectCacheHeaders(false)
                .allowHardware(Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
                // A little more of the covers stay decoded in memory: re-decoding on every pass
                // through the feed is one of the things that makes scrolling feel heavy, and it
                // is also what used to leave the next cover blank for a beat during a swipe.
                .memoryCache(
                    coil.memory.MemoryCache.Builder(this).maxSizePercent(0.30).build()
                )
                .diskCachePolicy(CachePolicy.DISABLED).build()
        } else {
            // Artwork is re-fetchable, so "unlimited" gets a real ceiling too: a quarter of the
            // free space, at most 1 GiB. A bigger cache is not more useful, it is just bigger —
            // and it was the one component that could keep growing for the whole life of the
            // install.
            val maxSize = when {
                cacheSize == -1 -> {
                    val usableSpace = cacheDir.resolve("coil").usableSpace
                    (usableSpace / 4).coerceIn(64L * 1024 * 1024, 1024L * 1024 * 1024)
                }
                else -> (cacheSize ?: 512) * 1024 * 1024L
            }

            ImageLoader.Builder(this).crossfade(true).respectCacheHeaders(false)
                .allowHardware(Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
                .memoryCache(
                    coil.memory.MemoryCache.Builder(this).maxSizePercent(0.30).build()
                ).diskCache(
                    DiskCache.Builder()
                        .directory(cacheDir.resolve("coil"))
                        .maxSizeBytes(maxSize)
                        .build()
                ).build()
        }
    }
}