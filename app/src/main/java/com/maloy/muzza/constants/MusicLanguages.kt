package com.maloy.muzza.constants

/**
 * The listener's music languages.
 *
 * This is not the interface language: it decides which catalogue YouTube Music is asked for, so
 * the home feed, the charts and the recommended shelf are in the languages the listener actually
 * listens to. Several can be picked at once; the first one is the primary and drives the feed.
 */
object MusicLanguages {
    /** Upper bound on the number of feeds one home refresh will request. */
    const val MAX_LANGUAGES = 4

    private const val SEPARATOR = ","

    /** Reads the stored list. Anything that is not a known language code is dropped. */
    fun parse(raw: String?): List<String> = raw.orEmpty()
        .split(SEPARATOR)
        .map { it.trim() }
        .filter { it.isNotEmpty() && LanguageCodeToName.containsKey(it) }
        .distinct()
        .take(MAX_LANGUAGES)

    fun encode(codes: List<String>): String = codes
        .filter { LanguageCodeToName.containsKey(it) }
        .distinct()
        .take(MAX_LANGUAGES)
        .joinToString(SEPARATOR)

    /**
     * The stored list, with the older single-language preference folded in so a value picked
     * before this setting existed is still honoured.
     */
    fun selected(raw: String?, legacy: String?): List<String> {
        val list = parse(raw)
        if (list.isNotEmpty()) return list
        return parse(legacy)
    }

    /** "Hindi", "Hindi + Tamil", … */
    fun describe(codes: List<String>): String = when (codes.size) {
        0 -> "Follow my phone"
        1 -> LanguageCodeToName[codes.first()] ?: "Follow my phone"
        else -> codes.take(3).joinToString(" + ") { LanguageCodeToName[it] ?: it } +
            if (codes.size > 3) " +${codes.size - 3}" else ""
    }
}
