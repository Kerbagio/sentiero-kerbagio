// Domain layer (pure rule): the last try when a search finds nothing. Latin spellings of one
// Lebanese name differ in vowels, ch/sh/c, q/k, a final h and "el/al" ("Beskenta", "Baskinta");
// with those removed, they share one "skeleton" (bsknt). Plain Kotlin, JVM-tested.
package com.anthony.sentiero.domain

/** What a skeleton points to: a name to search Open-Meteo with, or a bundled extra place. */
sealed interface SkeletonHit {
    data class Search(val query: String) : SkeletonHit
    data class Extra(val place: Place) : SkeletonHit
}

/**
 * The place whose skeleton equals the typed text's, if exactly one place has it. Used only after
 * a search found nothing, so it can never hide a real result. Short skeletons (under 3 letters)
 * match nothing: too many places share them.
 */
fun skeletonMatch(typed: String): SkeletonHit? {
    val key = placeSkeleton(typed)
    if (key.length < MIN_SKELETON) return null
    return SKELETONS[key]
}

/** "Beskenta" → "bsknt", "Bcharre" → "bsr", "Deir al Qamar" → "drkmr". */
fun placeSkeleton(text: String): String {
    val words = normalizePlaceName(text).split(' ')
        .filter { it.isNotEmpty() && it !in ARTICLES }        // "el", "al", "ech"... are optional
        .map { if (it.length > 2 && it.endsWith("h") && it[it.length - 2] in VOWELS) it.dropLast(1) else it } // Zahleh → Zahle
    var s = words.joinToString("")
    for ((from, to) in SOUNDS) s = s.replace(from, to)        // ch, sh → s; q, c → k; ...
    s = s.filter { it !in VOWELS }                            // vowels change the most
    return s.fold(StringBuilder()) { b, c -> if (b.isEmpty() || b.last() != c) b.append(c) else b }.toString() // rr → r
}

private const val MIN_SKELETON = 3
private const val VOWELS = "aeiouyw"
private val ARTICLES = setOf("el", "al", "ed", "ad", "ej", "ech", "es", "as", "ez", "az", "et", "at", "er", "ar", "en", "an", "ash", "l")
private val SOUNDS = listOf("ch" to "s", "sh" to "s", "kh" to "k", "gh" to "g", "th" to "t", "dh" to "d", "ph" to "f", "ck" to "k", "q" to "k", "c" to "k")

/** Every known spelling's skeleton → its place, keeping only skeletons that point to one place. */
private val SKELETONS: Map<String, SkeletonHit> by lazy {
    val hits = HashMap<String, MutableSet<SkeletonHit>>()
    fun add(spelling: String, hit: SkeletonHit) {
        val key = placeSkeleton(spelling)
        if (key.length >= MIN_SKELETON) hits.getOrPut(key) { mutableSetOf() }.add(hit)
    }
    PlaceData.knownNames.forEach { add(it, SkeletonHit.Search(it)) }
    PlaceData.aliases.forEach { (spelling, name) -> add(spelling, SkeletonHit.Search(name)) }
    PlaceData.extras.forEach { extra -> extra.spellings.forEach { add(it, SkeletonHit.Extra(extra.toPlace())) } }
    hits.filterValues { it.size == 1 }.mapValues { it.value.single() }
}
