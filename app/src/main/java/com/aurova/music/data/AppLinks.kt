package com.aurova.music.data

/**
 * The one place that says which GitHub repository Aurova belongs to.
 * Update checks (AppUpdater) and problem reports (ProblemReport) both read it from here,
 * so changing the repository later means editing this single line.
 */
object AppLinks {
    const val REPO = "vinxzoffcc/Aurova-Music"

    /**
     * Address of Aurova's website (no https://). Room invite links look like
     * https://<WEB_HOST>/t/ABCDE; the page opens the app (aurova://room/ABCDE) or offers the download.
     * Change this one line to your real website address.
     */
    const val WEB_HOST = "aurova-music.vercel.app"
}
