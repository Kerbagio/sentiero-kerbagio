// Domain layer (data): loads the Lebanese place-name files bundled with the app
// (app/src/main/resources/places, made by tools/build_place_data.py from GeoNames and
// OpenStreetMap). They are plain Java resources, so this stays free of Android code and JVM-tested.
package com.anthony.sentiero.domain

object PlaceData {

    /** Normalized spelling → the name Open-Meteo knows ("bcharre" → "Bsharri"). */
    val aliases: Map<String, String> by lazy {
        lines("aliases.tsv").associate { line ->
            val (spelling, name) = line.split('\t')
            spelling to name
        }
    }

    /** Every place name Open-Meteo returns in Lebanon (the skeleton match searches these). */
    val knownNames: List<String> by lazy { lines("names.tsv") }

    /** Places Open-Meteo doesn't list, with their coordinates and the spellings that find them. */
    val extras: List<ExtraPlace> by lazy {
        lines("extras.tsv").map { line ->
            val f = line.split('\t')
            ExtraPlace(f[0], f[1], f[2].toDouble(), f[3].toDouble(), f[4].split('|'))
        }
    }

    /** The file's lines, without blank lines and the "#" header. Read once, on first use. */
    private fun lines(file: String): List<String> {
        val stream = checkNotNull(PlaceData::class.java.getResourceAsStream("/places/$file")) { "missing /places/$file" }
        return stream.bufferedReader().useLines { all -> all.filter { it.isNotBlank() && !it.startsWith("#") }.toList() }
    }
}
