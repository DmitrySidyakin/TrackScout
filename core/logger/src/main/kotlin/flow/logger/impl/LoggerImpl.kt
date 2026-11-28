package flow.logger.impl

import android.util.Log
import flow.logger.api.Logger

/** Logs to logcat and to the [LogStoreImpl] file that testers can send. */
internal class LoggerImpl(
    private val tag: String,
    private val logStore: LogStoreImpl,
) : Logger {
    override fun i(message: () -> String) {
        val text = message()
        Log.i(tag, text)
        logStore.write('I', tag, text, null)
    }

    override fun d(message: () -> String) {
        val text = message()
        Log.d(tag, text)
        logStore.write('D', tag, text, null)
    }

    override fun d(t: Throwable?, message: () -> String) {
        val text = message()
        Log.d(tag, text, t)
        logStore.write('D', tag, text, t)
    }

    override fun e(message: () -> String) {
        val text = message()
        Log.e(tag, text)
        logStore.write('E', tag, text, null)
    }

    override fun e(t: Throwable?, message: () -> String) {
        val text = message()
        Log.e(tag, text, t)
        logStore.write('E', tag, text, t)
    }
}
