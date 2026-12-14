package com.maloy.muzza.di

import android.annotation.SuppressLint
import android.content.Context
import androidx.media3.database.DatabaseProvider
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.CacheEvictor
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import com.maloy.muzza.constants.MaxSongCacheSizeKey
import com.maloy.muzza.db.InternalDatabase
import com.maloy.muzza.db.MusicDatabase
import com.maloy.muzza.listentogether.ListenTogetherClient
import com.maloy.muzza.listentogether.ListenTogetherManager
import com.maloy.muzza.utils.dataStore
import com.maloy.muzza.utils.get
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ImageCache

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class PlayerCache

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DownloadCache

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Singleton
    @Provides
    fun provideDatabase(@ApplicationContext context: Context): MusicDatabase =
        InternalDatabase.newInstance(context)

    @Singleton
    @Provides
    fun provideDatabaseProvider(@ApplicationContext context: Context): DatabaseProvider =
        StandaloneDatabaseProvider(context)

    @Singleton
    @Provides
    @PlayerCache
    fun providePlayerCache(@ApplicationContext context: Context, databaseProvider: DatabaseProvider): SimpleCache {
        // Buffered stream chunks are disposable, so they belong in cacheDir rather than filesDir:
        // Android then reports them as Cache instead of App Data, "Clear cache" actually reclaims
        // them, and the system may evict them itself when the device runs low on space.
        val directory = context.cacheDir.resolve(STREAM_CACHE_DIRECTORY).apply { mkdirs() }
        val constructor = {
            SimpleCache(
                directory,
                streamCacheEvictor(context, directory),
                databaseProvider
            )
        }
        constructor().release()
        return constructor()
    }

    /**
     * Budget for the streaming cache.
     *
     * The preference is treated as a request, not a promise: the cache is additionally capped at
     * a tenth of the free space and at 1 GiB, so even the "unlimited" option can never grow until
     * the device runs out of space.
     */
    @SuppressLint("UsableSpace")
    private fun streamCacheEvictor(context: Context, directory: java.io.File): CacheEvictor {
        val requestedMb = context.dataStore[MaxSongCacheSizeKey] ?: DEFAULT_STREAM_CACHE_MB
        if (requestedMb == 0) return LeastRecentlyUsedCacheEvictor(0)

        val ceilingBytes = minOf(directory.usableSpace / 10, MAX_STREAM_CACHE_BYTES)
        val requestedBytes = if (requestedMb < 0) ceilingBytes else requestedMb * MIB
        return LeastRecentlyUsedCacheEvictor(requestedBytes.coerceIn(0L, ceilingBytes))
    }

    @Singleton
    @Provides
    @DownloadCache
    fun provideDownloadCache(@ApplicationContext context: Context, databaseProvider: DatabaseProvider): SimpleCache {
        val constructor = {
            SimpleCache(context.filesDir.resolve("download"), NoOpCacheEvictor(), databaseProvider)
        }
        constructor().release()
        return constructor()
    }
    @Provides
    @Singleton
    fun provideHttpClient(): HttpClient {
        return HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    coerceInputValues = true
                })
            }
        }
    }
    private const val STREAM_CACHE_DIRECTORY = "exoplayer"
    private const val DEFAULT_STREAM_CACHE_MB = 256
    private const val MIB = 1024L * 1024L
    private const val MAX_STREAM_CACHE_BYTES = 1024L * MIB

    @Singleton
    @Provides
    fun provideListenTogetherClient(
        @ApplicationContext context: Context,
    ): ListenTogetherClient = ListenTogetherClient(context)

    @Singleton
    @Provides
    fun provideListenTogetherManager(
        @ApplicationContext context: Context,
        client: ListenTogetherClient,
    ): ListenTogetherManager = ListenTogetherManager(client, context)
}
