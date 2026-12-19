// Domain layer (pure rules): links an upcoming hike to the journal (rule 14) and searches the
// journal (rule 13). It is plain Kotlin with no Android imports, so the matching is tested on
// the JVM, and the ViewModels only ask "is there a match?" instead of deciding it.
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

/** Rule 13: the route or the notes contain the text, in any case. A blank search matches every hike. */
fun matchesQuery(summary: CompletedSummary, query: String): Boolean {
    val q = query.trim()
    return q.isEmpty() ||
        summary.hike.routeName.contains(q, ignoreCase = true) ||
        summary.hike.notes.contains(q, ignoreCase = true)
}

const val MAX_EXCERPT = 140
