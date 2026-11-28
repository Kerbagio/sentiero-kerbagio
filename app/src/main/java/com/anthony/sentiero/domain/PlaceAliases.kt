// Domain layer (pure rule): Lebanese places are written many ways in Latin letters ("Bcharre",
// "Becharre", "Bsharri"), but Open-Meteo's place search knows one spelling per place. The
// bundled alias table (PlaceData) turns a known variant into that spelling. JVM-tested.
package com.anthony.sentiero.domain

import java.text.Normalizer
import java.util.Locale

/**
 * The text to send to the place search for what the user typed: the known spelling when the
 * typed text is a listed variant, otherwise the typed text itself (trimmed).
 */
fun placeSearchQuery(typed: String): String = PlaceData.aliases[normalizePlaceName(typed)] ?: typed.trim()

/** Lowercase, accents removed, hyphens and apostrophes as spaces, single spaces: "Bécharré " → "becharre". */
fun normalizePlaceName(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "") // the accent marks NFD split off
        .lowercase(Locale.ROOT)
        .replace('-', ' ')
        .replace('\'', ' ')
        .replace('`', ' ')
        .trim()
        .replace(Regex("\\s+"), " ")
