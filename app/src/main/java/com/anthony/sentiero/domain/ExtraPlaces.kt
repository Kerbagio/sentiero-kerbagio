// Domain layer (pure rule): villages and hiking spots that Open-Meteo's place search doesn't
// list. Their coordinates come bundled (PlaceData, from GeoNames and OpenStreetMap), so they can
// still be picked as an area: the forecast only needs coordinates. JVM-tested.
package com.anthony.sentiero.domain

/** One extra place: what the app shows, where it is, and the (normalized) spellings that find it. */
data class ExtraPlace(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val spellings: List<String>,
) {
    fun toPlace() = Place(name, region.ifEmpty { null }, "Lebanon", latitude, longitude)
}

/** Places whose spelling equals the typed text, and places that only start with it. */
data class ExtraMatches(val exact: List<Place>, val partial: List<Place>)

/** Matches need at least 3 letters, so a short prefix doesn't fill the list with extras. */
fun extraPlaceMatches(typed: String): ExtraMatches {
    val q = normalizePlaceName(typed)
    if (q.length < 3) return ExtraMatches(emptyList(), emptyList())
    val (exact, partial) = PlaceData.extras
        .filter { place -> place.spellings.any { it.startsWith(q) } }
        .partition { q in it.spellings }
    return ExtraMatches(exact.map { it.toPlace() }, partial.map { it.toPlace() })
}
