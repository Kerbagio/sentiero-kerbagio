// UI layer: "Share hike" in the ⋮ menu (2.19). It starts another app's screen, which needs a Context,
// so it stays out of the ViewModel. The message itself is a pure function, tested on the JVM.
package com.anthony.sentiero.ui.detail

import android.content.Context
import android.content.Intent
import com.anthony.sentiero.R

/** The message a friend receives. No area or an empty list just leaves that part out. */
fun shareText(title: String, dateLine: String, near: String?, packHeading: String, items: List<String>): String {
    val details = listOfNotNull(title, dateLine, near).joinToString("\n")
    if (items.isEmpty()) return details
    return details + "\n\n" + packHeading + "\n" + items.joinToString("\n") { "- $it" }
}

/**
 * An implicit intent: it says "send this text", not which app does it. Android's share sheet
 * then lists the apps that can (messages, email…). Nothing is sent until the user picks one.
 */
fun shareHike(context: Context, hike: HikeDetailUiState.Content) {
    val text = shareText(
        title = hike.title,
        dateLine = hike.subtitle,
        near = hike.area?.let { context.getString(R.string.trail_near, it) },
        packHeading = context.getString(R.string.share_pack_heading),
        items = hike.items.map { it.label }, // packed or not: a friend needs the whole list
    )
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, context.getString(R.string.share_hike)))
}
