package com.aurova.music.data

/**
 * Keeps public chat clean: blocks links and common ad or promo wording before a message is sent.
 * Pictures and stickers are never checked.
 */
object ChatGuard {
    private val link = Regex(
        "(https?://|www\\.|\\bt\\.me\\b|\\bwa\\.me\\b|\\bbit\\.ly\\b|\\b[a-z0-9-]+\\.(com|net|org|id|io|me|app|gg|link|xyz|site|online|shop|store|co)\\b)",
        RegexOption.IGNORE_CASE,
    )
    private val promo = Regex(
        "(\\bjasa\\b|\\bpromo\\b|\\bdiskon\\b|\\bopen\\s*order\\b|\\bjual\\s+murah\\b|\\bjoin\\s+grup\\b|\\bklik\\s+link\\b|\\bslot\\s+gacor\\b|\\bjudi\\b|\\btogel\\b|\\bpinjol\\b|\\bdaftar\\s+sekarang\\b)",
        RegexOption.IGNORE_CASE,
    )

    /** True when the text looks like a link or an ad, so it should not be sent. */
    fun blocked(text: String): Boolean {
        if (text.startsWith("data:")) return false
        return link.containsMatchIn(text) || promo.containsMatchIn(text)
    }
}
