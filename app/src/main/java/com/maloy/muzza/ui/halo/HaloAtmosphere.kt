package com.maloy.muzza.ui.halo

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.preferences.core.edit
import com.maloy.muzza.constants.ActiveAtmosphereKey
import com.maloy.muzza.constants.AdaptiveAtmosphereKey
import com.maloy.muzza.constants.HaloAnimationsKey
import com.maloy.muzza.constants.HaloDoubleTapLikeKey
import com.maloy.muzza.constants.HaloGesturesKey
import com.maloy.muzza.constants.HaloPlayerBackdrop
import com.maloy.muzza.constants.HaloPlayerBackdropKey
import com.maloy.muzza.constants.HaloPreset
import com.maloy.muzza.constants.HaloPresetKey
import com.maloy.muzza.constants.HaloSwipeTrackKey
import com.maloy.muzza.constants.HaloTapLyricsSeekKey
import com.maloy.muzza.constants.HeroImageAnchorKey
import com.maloy.muzza.constants.HeroImageAnchorXKey
import com.maloy.muzza.constants.HeroImageBlurKey
import com.maloy.muzza.constants.HeroImageZoomKey
import com.maloy.muzza.constants.HeroImageBrightnessKey
import com.maloy.muzza.constants.HeroImageFullBleedKey
import com.maloy.muzza.constants.HeroImageScrollBlurKey
import com.maloy.muzza.constants.HeroImageVersionKey
import com.maloy.muzza.constants.LyricsTextPositionKey
import com.maloy.muzza.constants.PlayerHeroBlurKey
import com.maloy.muzza.constants.PlayerHeroEnabledKey
import com.maloy.muzza.constants.SavedAtmospheresKey
import com.maloy.muzza.constants.SelectedThemeColorKey
import com.maloy.muzza.extensions.toEnum
import com.maloy.muzza.utils.dataStore
import com.maloy.muzza.utils.get
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * An Atmosphere is a complete saved visual configuration: wallpaper, preset, palette, blur and
 * brightness, player surface, lyrics placement and motion. Applying one must never touch
 * playback state - it only writes preferences.
 */
data class HaloAtmosphere(
    val id: String,
    val name: String,
    val preset: HaloPreset,
    val accent: Int,
    val heroVersion: Long,
    val anchor: Float,
    val blur: Int,
    val brightness: Float,
    val scrollBlur: Boolean,
    val adaptive: Boolean,
    val playerBackdrop: HaloPlayerBackdrop,
    val playerBlur: Int,
    val animations: Boolean,
    val builtIn: Boolean = false,
) {
    val hasWallpaper: Boolean get() = heroVersion > 0L && !builtIn

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("preset", preset.name)
        put("accent", accent)
        put("heroVersion", heroVersion)
        put("anchor", anchor.toDouble())
        put("blur", blur)
        put("brightness", brightness.toDouble())
        put("scrollBlur", scrollBlur)
        put("adaptive", adaptive)
        put("playerBackdrop", playerBackdrop.name)
        put("playerBlur", playerBlur)
        put("animations", animations)
    }
}

object HaloAtmospheres {
    private const val MAX_SAVED = 24

    fun fromJson(json: JSONObject): HaloAtmosphere? = runCatching {
        HaloAtmosphere(
            id = json.getString("id"),
            name = json.getString("name"),
            preset = json.optString("preset").toEnum(defaultValue = HaloPreset.GLASS),
            accent = json.optInt("accent", HaloOffWhite.toArgb()),
            heroVersion = json.optLong("heroVersion", 0L),
            anchor = json.optDouble("anchor", 0.5).toFloat(),
            blur = json.optInt("blur", 0),
            brightness = json.optDouble("brightness", 0.28).toFloat(),
            scrollBlur = json.optBoolean("scrollBlur", true),
            adaptive = json.optBoolean("adaptive", false),
            playerBackdrop = json.optString("playerBackdrop")
                .toEnum(defaultValue = HaloPlayerBackdrop.COVER),
            playerBlur = json.optInt("playerBlur", 16),
            animations = json.optBoolean("animations", true),
        )
    }.getOrNull()

    fun decode(raw: String?): List<HaloAtmosphere> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.let(::fromJson)
            }
        }.getOrDefault(emptyList())
    }

    fun encode(items: List<HaloAtmosphere>): String {
        val array = JSONArray()
        items.forEach { array.put(it.toJson()) }
        return array.toString()
    }

    suspend fun saved(context: Context): List<HaloAtmosphere> = withContext(Dispatchers.IO) {
        decode(context.dataStore.get(SavedAtmospheresKey, ""))
    }

    suspend fun saveCurrent(context: Context, name: String): HaloAtmosphere {
        val current = capture(context).copy(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Untitled" },
        )
        val existing = saved(context).filterNot { it.id == current.id }
        val updated = (listOf(current) + existing).take(MAX_SAVED)
        write(context, updated)
        context.dataStore.edit { it[ActiveAtmosphereKey] = current.id }
        return current
    }

    suspend fun rename(context: Context, id: String, name: String) {
        val updated = saved(context).map {
            if (it.id == id) it.copy(name = name.trim().ifBlank { it.name }) else it
        }
        write(context, updated)
    }

    suspend fun delete(context: Context, id: String) {
        write(context, saved(context).filterNot { it.id == id })
    }

    private suspend fun write(context: Context, items: List<HaloAtmosphere>) {
        withContext(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                prefs[SavedAtmospheresKey] = encode(items)
            }
        }
    }

    /** Snapshot of the live configuration. */
    suspend fun capture(context: Context): HaloAtmosphere = withContext(Dispatchers.IO) {
        HaloAtmosphere(
            id = UUID.randomUUID().toString(),
            name = "",
            preset = context.dataStore.get(HaloPresetKey, "").toEnum(HaloPreset.PREMIUM),
            accent = context.dataStore.get(SelectedThemeColorKey, HaloOffWhite.toArgb()),
            heroVersion = context.dataStore.get(HeroImageVersionKey, 0L),
            anchor = context.dataStore.get(HeroImageAnchorKey, 0.5f),
            blur = context.dataStore.get(HeroImageBlurKey, 0),
            brightness = context.dataStore.get(HeroImageBrightnessKey, 0.28f),
            scrollBlur = context.dataStore.get(HeroImageScrollBlurKey, false),
            adaptive = context.dataStore.get(AdaptiveAtmosphereKey, false),
            playerBackdrop = context.dataStore.get(HaloPlayerBackdropKey, "")
                .toEnum(HaloPlayerBackdrop.COVER),
            playerBlur = context.dataStore.get(PlayerHeroBlurKey, 16),
            animations = context.dataStore.get(HaloAnimationsKey, true),
        )
    }

    /**
     * Restores every visual preference of [atmosphere]. Missing wallpaper files fall back to the
     * generated gradient rather than a blank screen.
     */
    suspend fun apply(context: Context, atmosphere: HaloAtmosphere) = withContext(Dispatchers.IO) {
        val heroExists = HaloHero.fileFor(context, atmosphere.heroVersion) != null
        context.dataStore.edit { prefs ->
            prefs[HaloPresetKey] = atmosphere.preset.name
            prefs[SelectedThemeColorKey] = atmosphere.accent
            prefs[AdaptiveAtmosphereKey] = atmosphere.adaptive
            prefs[HeroImageVersionKey] = if (heroExists) atmosphere.heroVersion else 0L
            prefs[HeroImageAnchorKey] = atmosphere.anchor
            prefs[HeroImageAnchorXKey] = 0.5f
            prefs[HeroImageZoomKey] = 1f
            prefs[HeroImageBlurKey] = atmosphere.blur
            prefs[HeroImageBrightnessKey] = atmosphere.brightness
            prefs[HeroImageScrollBlurKey] = atmosphere.scrollBlur
            prefs[HeroImageFullBleedKey] = true
            // Blur stays opt-in: applying a look never turns it on behind the user's back.
            prefs[PlayerHeroEnabledKey] = false
            prefs[HaloPlayerBackdropKey] = atmosphere.playerBackdrop.name
            prefs[PlayerHeroBlurKey] = atmosphere.playerBlur
            prefs[HaloAnimationsKey] = atmosphere.animations
            prefs[ActiveAtmosphereKey] = atmosphere.id
        }
    }

    suspend fun reset(context: Context) = withContext(Dispatchers.IO) {
        HaloHero.deleteAll(context)
        context.dataStore.edit { prefs ->
            prefs[HaloPresetKey] = HaloPreset.PREMIUM.name
            prefs[SelectedThemeColorKey] = HaloOffWhite.toArgb()
            prefs[AdaptiveAtmosphereKey] = false
            prefs[HeroImageVersionKey] = 0L
            prefs[HeroImageAnchorKey] = 0.5f
            prefs[HeroImageAnchorXKey] = 0.5f
            prefs[HeroImageZoomKey] = 1f
            prefs[HeroImageBlurKey] = 0
            prefs[HeroImageBrightnessKey] = 0.28f
            prefs[HeroImageScrollBlurKey] = false
            prefs[HeroImageFullBleedKey] = true
            prefs[PlayerHeroEnabledKey] = false
            prefs[HaloPlayerBackdropKey] = HaloPlayerBackdrop.COVER.name
            prefs[PlayerHeroBlurKey] = 16
            prefs[HaloAnimationsKey] = true
            prefs[HaloGesturesKey] = true
            prefs[HaloSwipeTrackKey] = true
            prefs[HaloDoubleTapLikeKey] = true
            prefs[HaloTapLyricsSeekKey] = true
            prefs[LyricsTextPositionKey] = "CENTER"
            prefs[ActiveAtmosphereKey] = ""
        }
    }

    /**
     * Four reference looks offered before the user saves anything of their own. They deliberately
     * differ in preset, accent, blur and motion so the previews are not the same card recoloured.
     */
    fun starters(): List<HaloAtmosphere> = listOf(
        HaloAtmosphere(
            id = "starter:golden_hour",
            name = "Golden Hour",
            preset = HaloPreset.PREMIUM,
            accent = 0xFFD08A4E.toInt(),
            heroVersion = 0L,
            anchor = 0.5f,
            blur = 0,
            brightness = 0.16f,
            scrollBlur = true,
            adaptive = true,
            playerBackdrop = HaloPlayerBackdrop.HERO,
            playerBlur = 22,
            animations = true,
            builtIn = true,
        ),
        HaloAtmosphere(
            id = "starter:midnight",
            name = "Midnight",
            preset = HaloPreset.AMOLED,
            accent = 0xFF8592C4.toInt(),
            heroVersion = 0L,
            anchor = 0.5f,
            blur = 4,
            brightness = 0.52f,
            scrollBlur = false,
            adaptive = false,
            playerBackdrop = HaloPlayerBackdrop.SOLID,
            playerBlur = 0,
            animations = false,
            builtIn = true,
        ),
        HaloAtmosphere(
            id = "starter:dreamscape",
            name = "Dreamscape",
            preset = HaloPreset.GLASS,
            accent = 0xFF9C7CC4.toInt(),
            heroVersion = 0L,
            anchor = 0.5f,
            blur = 18,
            brightness = 0.26f,
            scrollBlur = true,
            adaptive = true,
            playerBackdrop = HaloPlayerBackdrop.HERO,
            playerBlur = 30,
            animations = true,
            builtIn = true,
        ),
        HaloAtmosphere(
            id = "starter:monochrome",
            name = "Monochrome",
            preset = HaloPreset.IMMERSIVE,
            accent = 0xFF9E9E9E.toInt(),
            heroVersion = 0L,
            anchor = 0.5f,
            blur = 0,
            brightness = 0.34f,
            scrollBlur = true,
            adaptive = false,
            playerBackdrop = HaloPlayerBackdrop.ARTWORK,
            playerBlur = 0,
            animations = false,
            builtIn = true,
        ),
    )
}
