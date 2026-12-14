package com.maloy.muzza.constants

/**
 * English names for the music languages, used wherever a listener has to *find* a language rather
 * than read it in its own script. Searching "tamil" in a list that only says "தமிழ்" — or
 * "kannada" in a list that only says "ಕನ್ನಡ" — is why the picker felt unusable, so the picker and
 * its search read these names and [LanguageCodeToName] stays as the localised display name.
 */
object HaloLanguageNames {
    private val english: Map<String, String> = mapOf(
        "af" to "Afrikaans",
        "az" to "Azerbaijani",
        "id" to "Indonesian",
        "ms" to "Malay",
        "ca" to "Catalan",
        "cs" to "Czech",
        "da" to "Danish",
        "de" to "German",
        "et" to "Estonian",
        "en-GB" to "English (UK)",
        "en" to "English (US)",
        "es" to "Spanish (Spain)",
        "es-419" to "Spanish (Latin America)",
        "eu" to "Basque",
        "fil" to "Filipino",
        "fr" to "French",
        "fr-CA" to "French (Canada)",
        "gl" to "Galician",
        "hr" to "Croatian",
        "zu" to "Zulu",
        "is" to "Icelandic",
        "it" to "Italian",
        "sw" to "Swahili",
        "lt" to "Lithuanian",
        "hu" to "Hungarian",
        "nl" to "Dutch",
        "no" to "Norwegian",
        "or" to "Odia",
        "uz" to "Uzbek",
        "pl" to "Polish",
        "pt-PT" to "Portuguese (Portugal)",
        "pt" to "Portuguese (Brazil)",
        "ro" to "Romanian",
        "sq" to "Albanian",
        "sk" to "Slovak",
        "sl" to "Slovenian",
        "fi" to "Finnish",
        "sv" to "Swedish",
        "bo" to "Tibetan",
        "vi" to "Vietnamese",
        "tr" to "Turkish",
        "bg" to "Bulgarian",
        "ky" to "Kyrgyz",
        "kk" to "Kazakh",
        "mk" to "Macedonian",
        "mn" to "Mongolian",
        "ru" to "Russian",
        "sr" to "Serbian",
        "uk" to "Ukrainian",
        "el" to "Greek",
        "hy" to "Armenian",
        "iw" to "Hebrew",
        "ur" to "Urdu",
        "ar" to "Arabic",
        "fa" to "Persian",
        "ne" to "Nepali",
        "mr" to "Marathi",
        "hi" to "Hindi",
        "bn" to "Bengali",
        "pa" to "Punjabi",
        "gu" to "Gujarati",
        "ta" to "Tamil",
        "te" to "Telugu",
        "kn" to "Kannada",
        "ml" to "Malayalam",
        "si" to "Sinhala",
        "th" to "Thai",
        "lo" to "Lao",
        "my" to "Burmese",
        "ka" to "Georgian",
        "am" to "Amharic",
        "km" to "Khmer",
        "zh-CN" to "Chinese (Simplified)",
        "zh-TW" to "Chinese (Traditional)",
        "zh-HK" to "Chinese (Hong Kong)",
        "ja" to "Japanese",
        "ko" to "Korean",
    )

    /** English name first, so the picker reads in one alphabet end to end. */
    fun of(code: String): String = english[code] ?: LanguageCodeToName[code] ?: code

    /** The picker's rows: every language, sorted by its English name. */
    val pickerEntries: List<Pair<String, String>> =
        english.entries.map { it.key to it.value }.sortedBy { it.second.lowercase() }
}
