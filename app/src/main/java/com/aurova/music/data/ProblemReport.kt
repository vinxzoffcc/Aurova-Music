package com.aurova.music.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Crash and problem reports. Nothing is ever sent by itself: a crash is saved on the phone,
 * and the next launch asks whether to send it; "Report a Problem" in Settings does the same
 * on demand. Sending opens the mail app with the report filled in.
 * Reports never include sign-in data, cookies, links with tokens or email addresses.
 */
object ProblemReport {
    private var dir: File? = null

    /** Saves any crash for the next launch, then lets Android close the app as usual. */
    fun init(context: Context) {
        val app = context.applicationContext
        dir = File(app.filesDir, "crash").apply { mkdirs() }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val text = buildString {
                    appendLine("Crash on thread \"${thread.name}\" at ${stamp()}")
                    appendLine()
                    appendLine(redact(error.stackTraceToString()).take(6_000))
                }
                File(dir, "last-crash.txt").writeText(text)
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** The crash saved last time, if the app crashed. */
    fun pendingCrash(): String? = dir?.let { File(it, "last-crash.txt") }?.takeIf { it.exists() }?.readText()

    fun clearCrash() {
        dir?.let { File(it, "last-crash.txt").delete() }
    }

    /** Short device line used in reports: app version, Android and phone model. */
    fun deviceInfo(context: Context): String {
        val version = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).let { "${it.versionName} (${it.longVersionCode})" }
        }.getOrDefault("?")
        return "Aurova $version\nAndroid ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n${Build.MANUFACTURER} ${Build.MODEL}\n${Locale.getDefault().toLanguageTag()}"
    }

    /** Opens the mail app with the report filled in; the user reads it before sending. */
    fun email(context: Context, subject: String, body: String, attachments: List<Uri> = emptyList()) {
        val multi = attachments.size > 1
        val base = Intent(if (multi) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND).apply {
            type = "message/rfc822"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(Contact.REPORT_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            if (multi) putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(attachments))
            else if (attachments.isNotEmpty()) putExtra(Intent.EXTRA_STREAM, attachments.first())
            if (attachments.isNotEmpty()) {
                clipData = ClipData.newRawUri("", attachments.first()).also { cd -> attachments.drop(1).forEach { cd.addItem(ClipData.Item(it)) } }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        // No mail app: the chooser would open empty and look like nothing happened. Say so instead.
        if (base.resolveActivity(context.packageManager) == null) error("no mail app")
        val chooser = Intent.createChooser(base, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(chooser)
    }

    /** Sends a crash or problem report by mail (the full text is also copied to the clipboard). */
    suspend fun send(context: Context, crash: String?) {
        val report = build(context, crash)
        context.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("Aurova report", report))
        val title = if (crash != null) "Crash: " + crash.lineSequence().drop(2).firstOrNull()?.take(80).orEmpty()
        else "Laporan Aurova"
        email(context, title, report.take(20_000))
    }

    private suspend fun build(context: Context, crash: String?): String = withContext(Dispatchers.IO) {
        val version = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).let { "${it.versionName} (${it.longVersionCode})" }
        }.getOrDefault("?")
        buildString {
            appendLine("Apa yang terjadi? (tulis di sini)")
            appendLine()
            appendLine("Perangkat")
            appendLine("- Aurova $version")
            appendLine("- Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("- Language: ${Locale.getDefault().toLanguageTag()}")
            if (crash != null) {
                appendLine()
                appendLine("Crash")
                appendLine("```")
                appendLine(crash.trim())
                appendLine("```")
            }
            appendLine()
            appendLine("Log terbaru")
            appendLine("```")
            appendLine(recentLog())
            appendLine("```")
        }
    }

    /** The app's own recent log lines (an app can only read its own), cleaned of anything private. */
    private fun recentLog(): String = runCatching {
        val proc = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-t", "250", "-v", "time", "--pid", Process.myPid().toString()))
        val lines = proc.inputStream.bufferedReader().readLines()
        lines.filter { l -> KEEP_TAGS.any { it in l } }
            .takeLast(120)
            .joinToString("\n") { redact(it) }
            .ifBlank { "(no log lines)" }
    }.getOrDefault("(log unavailable)")

    private val KEEP_TAGS = listOf("Aurova", "AndroidRuntime", "ExoPlayer", "MediaSession", "System.err")

    /** Strips sign-in data, tokens in links, and email addresses. */
    fun redact(text: String): String = text
        .replace(Regex("""(?i)(authorization|cookie)\s*[=:][^\n]*"""), "$1=[removed]")
        .replace(Regex("""(?i)(cookie|sapisid|authorization|set-cookie|__secure-[\w-]+|token|signature|sig|key)\s*[=:]\s*[^\s,;&"]+"""), "$1=[removed]")
        .replace(Regex("""https?://([^/\s"']+)[^\s"']*"""), "https://$1/…")
        .replace(Regex("""[\w.+-]+@[\w-]+\.[\w.-]+"""), "[email]")

    private fun stamp() = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
}
