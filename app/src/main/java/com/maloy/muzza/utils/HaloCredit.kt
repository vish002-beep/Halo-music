package com.maloy.muzza.utils

/**
 * The signature that travels out with anything shared from HALO.
 *
 * Kept in one place so every share sheet says the same thing, and so a blank share text is never
 * turned into a floating credit on its own.
 */
fun haloShare(text: String): String = if (text.isBlank()) text else "$text\n\nvia HALO · made by VISHRANTH"
