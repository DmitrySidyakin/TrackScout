package flow.logger.impl

import android.content.Context
import android.os.Build
import android.webkit.WebView
import dagger.hilt.android.qualifiers.ApplicationContext
import flow.logger.api.LogStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Appends log lines to `files/logs/flow.log`, keeping the previous [MaxFileBytes] in
 * `flow.log.1`. Session cookies and passwords are removed from the lines before they are written.
 */
@Singleton
internal class LogStoreImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : LogStore {
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "LogStore").apply { isDaemon = true }
    }
    private val logDir by lazy { File(context.filesDir, "logs").apply { mkdirs() } }
    private val logFile by lazy { File(logDir, "flow.log") }
    private val oldLogFile by lazy { File(logDir, "flow.log.1") }
    private val timeFormat = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)

    override val isEnabled: Boolean = true

    fun write(level: Char, tag: String, message: String, throwable: Throwable?) {
        val time = Date()
        val thread = Thread.currentThread().name
        executor.execute {
            runCatching {
                val text = buildString {
                    append(timeFormat.format(time)).append(' ').append(level).append(' ')
                    append(tag).append(" [").append(thread).append("] ")
                    append(redact(message))
                    if (throwable != null) {
                        append('\n').append(redact(throwable.stackTraceString()))
                    }
                    append('\n')
                }
                if (logFile.length() > MaxFileBytes) {
                    oldLogFile.delete()
                    logFile.renameTo(oldLogFile)
                }
                logFile.appendText(text)
            }
        }
    }

    override suspend fun export(): File? = withContext(Dispatchers.IO) {
        // Wait for the lines written so far.
        runCatching { executor.submit {}.get() }
        val exportDir = File(context.cacheDir, "logs").apply {
            mkdirs()
            listFiles()?.forEach(File::delete)
        }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val file = File(exportDir, "flow-log-$stamp.txt")
        file.printWriter().use { out ->
            out.println(header())
            out.println()
            listOf(oldLogFile, logFile).filter(File::exists).forEach { log ->
                log.bufferedReader().use { it.copyTo(out) }
            }
        }
        file
    }

    private fun header(): String {
        val packageInfo = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val webView = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WebView.getCurrentWebViewPackage()?.let { "${it.packageName} ${it.versionName}" }
            } else {
                null
            }
        }.getOrNull()
        return buildString {
            appendLine("App: ${context.packageName} ${packageInfo?.versionName}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            append("WebView: ${webView ?: "unknown"}")
        }
    }

    private fun Throwable.stackTraceString(): String {
        val writer = StringWriter()
        printStackTrace(PrintWriter(writer))
        return writer.toString()
    }

    private companion object {
        const val MaxFileBytes = 1024L * 1024

        /** Session cookies and passwords, including the proxy's in logged settings. */
        val Secrets = Regex(
            "((?:bb_session|cf_clearance|__cf_bm|bb_ssl|password|login_password)=)[^;,)&\\s]*",
            RegexOption.IGNORE_CASE,
        )

        /** A password in a logged object, such as `PasswordChanged(value=TextFieldValue(text='…'`. */
        val PasswordText = Regex("(Password\\w*\\(.*?text=')[^']*'")

        fun redact(text: String): String {
            return PasswordText.replace(Secrets.replace(text, "$1***"), "$1***'")
        }
    }
}
