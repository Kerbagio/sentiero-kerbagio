// Domain layer (pure rules): links an upcoming hike to the journal (rule 14). It is plain
// Kotlin with no Android imports, so the matching and the excerpt are tested on the JVM, and
// the ViewModel only asks "is there a match?" instead of deciding it.
package com.anthony.sentiero.domain

/**
 * Rule 14: the completed hike with the same route name (trimmed, any case; CEO-7: the same
 * name only, so "Jabal Moussa" doesn't match "Jabal Moussa Reserve"). [completed] is already
 * in Completed order (newest first), so the first match is the most recent one.
 */
fun sameRouteMatch(hike: Hike, completed: List<CompletedSummary>): Hike? =
    completed.map { it.hike }
        .firstOrNull { it.id != hike.id && it.routeName.trim().equals(hike.routeName.trim(), ignoreCase = true) }

/** The notes on one line, cut at 140 characters; null when blank ("You hiked this on <date>."). */
fun noteExcerpt(notes: String): String? {
    val flat = notes.trim().replace(Regex("\\s+"), " ")
    return when {
        flat.isEmpty() -> null
        flat.length <= MAX_EXCERPT -> flat
        else -> flat.take(MAX_EXCERPT).trimEnd() + "…"
    }
}

const val MAX_EXCERPT = 140
