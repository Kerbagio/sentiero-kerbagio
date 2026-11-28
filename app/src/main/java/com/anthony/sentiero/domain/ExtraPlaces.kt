// Domain layer (pure data + rule): hiking villages and spots that Open-Meteo's place search
// doesn't list (Baskinta, Laqlouq, Qadisha...). Their coordinates come from OpenStreetMap, so they
// can still be picked as an area: the forecast only needs coordinates. Plain Kotlin, JVM-tested.
package com.anthony.sentiero.domain

/** One extra place: what the app shows, where it is, and the (normalized) spellings that find it. */
data class ExtraPlace(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val spellings: List<String>,
) {
    fun toPlace() = Place(name, region, "Lebanon", latitude, longitude)
}

/** Places whose spelling equals the typed text, and places that only start with it. */
data class ExtraMatches(val exact: List<Place>, val partial: List<Place>)

/** Matches need at least 3 letters, so a short prefix doesn't fill the list with extras. */
fun extraPlaceMatches(typed: String): ExtraMatches {
    val q = normalizePlaceName(typed)
    if (q.length < 3) return ExtraMatches(emptyList(), emptyList())
    val (exact, partial) = EXTRA_PLACES
        .filter { place -> place.spellings.any { it.startsWith(q) } }
        .partition { q in it.spellings }
    return ExtraMatches(exact.map { it.toPlace() }, partial.map { it.toPlace() })
}

/**
 * Checked on 28 Nov 2026: Open-Meteo (Lebanon only, with the spelling table) found none of
 * these, and OpenStreetMap's Nominatim gave each one's coordinates (a village where there is one,
 * otherwise the valley, peak or nature reserve). Region uses Open-Meteo's names, so rows look alike.
 * Place data © OpenStreetMap contributors (ODbL). Not found in either: Qammouaa, Kfarbnine,
 * Ouyoun el Simane.
 */
val EXTRA_PLACES: List<ExtraPlace> = listOf(
    ExtraPlace("Ain Ata", "Bekaa", 33.43618, 35.77893, listOf("ain aata", "ain ata", "ayn ata", "ein ata")),
    ExtraPlace("Ain Hirsha", "Bekaa", 33.45621, 35.7828, listOf("ain hircha", "ain hirsha", "ayn hirsha", "ein hirsha")),
    ExtraPlace("Aitanit", "Bekaa", 33.56127, 35.67064, listOf("aita nit", "aitanit", "aytaneet", "aytanit")),
    ExtraPlace("Akkar el Atika", "Akkar", 34.52486, 36.2418, listOf("aakkar el attiqa", "akkar al atika", "akkar al atiqa", "akkar atika", "akkar el atika", "akkar el atiqa")),
    ExtraPlace("Andqet", "Akkar", 34.58707, 36.30576, listOf("aandaket", "aandqet", "andaket", "andket", "andqet")),
    ExtraPlace("Annaya", "Mount Lebanon", 34.11635, 35.754, listOf("aannaya", "anaya", "annaya", "annaya monastery")),
    ExtraPlace("Baskinta", "Mount Lebanon", 33.945, 35.78801, listOf("baskenta", "baskinata", "baskinta", "baskinte", "biskinta")),
    ExtraPlace("Chnaniir", "Mount Lebanon", 34.00633, 35.66682, listOf("chnaniir", "chnanir", "shnaniir", "shnanir")),
    ExtraPlace("Chouwen", "Mount Lebanon", 34.07364, 35.77552, listOf("chouane", "chouene", "chouwen", "chouwen lake", "shouane", "shouwen")),
    ExtraPlace("Diman", "North Lebanon", 34.24568, 35.95139, listOf("al diman", "diman", "dimane", "dimen", "el diman")),
    ExtraPlace("Fnaydek", "Akkar", 34.47571, 36.18305, listOf("fnaidek", "fnaideq", "fnaydek", "fnaydeq", "fneidek")),
    ExtraPlace("Ghbaleh", "Mount Lebanon", 34.05369, 35.72272, listOf("ghbala", "ghbale", "ghbaleh", "ghebaleh")),
    ExtraPlace("Ghineh", "Mount Lebanon", 34.04029, 35.7084, listOf("ghenneh", "ghinah", "ghine", "ghineh")),
    ExtraPlace("Horsh Ehden", "North Lebanon", 34.30625, 35.99203, listOf("horch ehden", "horsh", "horsh ehden", "horsh ehden nature reserve", "horsh ihdin")),
    ExtraPlace("Jeita", "Mount Lebanon", 33.95095, 35.64475, listOf("jaita", "jaitta", "jeita", "jeita grotto", "jeitta")),
    ExtraPlace("Jrebta", "Mount Lebanon", 34.14062, 35.72131, listOf("jrabta", "jrebta", "jrebte")),
    ExtraPlace("Karm Shbat", "Akkar", 34.50822, 36.28219, listOf("karm chbat", "karm shbat", "karm sheibat")),
    ExtraPlace("Kfarhouna", "South Governorate", 33.49392, 35.5851, listOf("kfar houna", "kfar huna", "kfarhouna", "kfarhuna")),
    ExtraPlace("Kfarsghab", "North Lebanon", 34.27848, 35.96272, listOf("kfar sghab", "kfarsghab", "kfarsghap")),
    ExtraPlace("Laqlouq", "Mount Lebanon", 34.13881, 35.87346, listOf("laklouk", "laklouq", "lakluk", "laqlouq", "laqluq")),
    ExtraPlace("Mchati", "Mount Lebanon", 34.04995, 35.76266, listOf("mchati", "mechati", "mishati", "mshati")),
    ExtraPlace("Mnaitra", "Mount Lebanon", 34.07374, 35.88919, listOf("al mnaitra", "el mnaitra", "mnaitra", "mnaytra")),
    ExtraPlace("Moukhtara", "Mount Lebanon", 33.65738, 35.61336, listOf("al moukhtara", "el moukhtara", "mokhtara", "moukhtara", "mukhtara")),
    ExtraPlace("Mrosti", "Mount Lebanon", 33.62264, 35.64859, listOf("mresti", "mristi", "mrosti", "mrousti")),
    ExtraPlace("Mseilha", "North Lebanon", 34.27589, 35.69811, listOf("msailha", "msaylha", "mseilha", "mseilha fort")),
    ExtraPlace("Mtein", "Mount Lebanon", 33.89307, 35.74365, listOf("al mtein", "el mtein", "mtayn", "mtein", "mteyn")),
    ExtraPlace("Qadisha Valley", "North Lebanon", 34.28182, 35.95475, listOf("kadicha", "kadisha", "kadisha valley", "qadicha", "qadisha", "qadisha valley", "wadi qadisha")),
    ExtraPlace("Qannoubine", "North Lebanon", 34.25041, 35.97083, listOf("kannoubine", "qannoubin", "qannoubine", "qannoubine valley", "qannubin", "wadi qannoubine")),
    ExtraPlace("Qornet es Sawda", "North Lebanon", 34.30128, 36.11513, listOf("kornet es sawda", "qornet", "qornet al sawda", "qornet el sawda", "qornet es sawda", "qurnat as sawda")),
    ExtraPlace("Sir ed Danniyeh", "North Lebanon", 34.38423, 36.02729, listOf("danniyeh", "dinniyeh", "sir al dinniyeh", "sir danniyeh", "sir dinniyeh", "sir ed danniyeh", "sir el dinniyeh")),
    ExtraPlace("Smar Jbeil", "North Lebanon", 34.21922, 35.68656, listOf("smar jbail", "smar jbeil", "smarjbeil")),
    ExtraPlace("Wata el Joz", "Mount Lebanon", 34.01527, 35.75741, listOf("wata al jawz", "wata el jouz", "wata el joz", "watta al jawz", "watta el joz")),
    ExtraPlace("Zaarour", "Mount Lebanon", 33.9225, 35.80248, listOf("zaarour", "zaarour club", "zaarur", "zarour")),
)
