package com.maloy.muzza.ui.halo

/**
 * The shelves on Home that the listener can reorder or hide.
 *
 * The YouTube feed's own sections are not here: they arrive from the server with their own order
 * and no stable names. These are the shelves HALO builds itself, so their order is ours to keep.
 */
object HomeShelves {
    const val RECOMMENDED = "recommended"

    /** The listener's own playlists: one tap from the start screen instead of a hunt. */
    const val PLAYLISTS = "playlists"

    /** Built from what this listener actually plays: seeds in history, expanded to neighbours. */
    const val ACTIVITY = "activity"
    const val KANNADA = "kannada"
    const val LANGUAGE = "language"
    const val RECENT_ACTIVITY = "recent_activity"
    const val SPEED_DIAL = "speed_dial"

    val all = listOf(RECOMMENDED, PLAYLISTS, ACTIVITY, KANNADA, LANGUAGE, RECENT_ACTIVITY, SPEED_DIAL)

    fun label(key: String): String = when (key) {
        RECOMMENDED -> "Recommended for you"
        PLAYLISTS -> "Your playlists"
        ACTIVITY -> "Because you've been listening"
        KANNADA -> "Kannada shelf"
        LANGUAGE -> "Language shelf"
        RECENT_ACTIVITY -> "Recent activity"
        SPEED_DIAL -> "Speed dial"
        else -> key
    }

    fun description(key: String): String = when (key) {
        RECOMMENDED -> "Picks that rotate through the session"
        PLAYLISTS -> "Everything you saved, ready to open"
        ACTIVITY -> "Songs next to the ones you actually play"
        KANNADA -> "Kannada songs, always on unless you hide it"
        LANGUAGE -> "A second language, alongside Kannada"
        RECENT_ACTIVITY -> "Albums, playlists and artists you opened lately"
        SPEED_DIAL -> "Your pinned shortcuts"
        else -> ""
    }

    /**
     * The stored order with anything unknown dropped and anything missing appended, so a shelf
     * added in a later version still appears for someone who already saved an order.
     */
    fun parseOrder(raw: String?): List<String> {
        val stored = raw.orEmpty().split(',').map { it.trim() }.filter { it in all }.distinct()
        // A shelf added in a later version is slotted into its default position rather than
        // pushed to the bottom, so someone with a saved order still sees Kannada next to the
        // Recommended shelf instead of after everything else.
        val result = stored.toMutableList()
        all.forEachIndexed { defaultIndex, key ->
            if (key in result) return@forEachIndexed
            val insertAt = result.indexOfFirst { existing ->
                all.indexOf(existing) > defaultIndex
            }
            if (insertAt == -1) result.add(key) else result.add(insertAt, key)
        }
        return result
    }

    fun encodeOrder(order: List<String>): String =
        order.filter { it in all }.distinct().joinToString(",")

    fun parseHidden(raw: String?): Set<String> =
        raw.orEmpty().split(',').map { it.trim() }.filter { it in all }.toSet()

    fun encodeHidden(hidden: Set<String>): String = hidden.filter { it in all }.joinToString(",")

    /** Moves one shelf up (-1) or down (+1), keeping the whole list. */
    fun move(order: List<String>, key: String, direction: Int): List<String> {
        val current = order.toMutableList()
        val from = current.indexOf(key)
        if (from == -1) return current
        val to = (from + direction).coerceIn(0, current.size - 1)
        if (from == to) return current
        current.removeAt(from)
        current.add(to, key)
        return current
    }
}
