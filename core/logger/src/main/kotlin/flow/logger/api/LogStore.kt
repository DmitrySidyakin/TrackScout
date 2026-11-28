package flow.logger.api

import java.io.File

/**
 * Keeps the app's log in a file so testers can send it, see [export].
 *
 * [isEnabled] tells whether the log can be sent.
 */
interface LogStore {
    val isEnabled: Boolean

    /**
     * Writes the log, prefixed with the app, device and WebView versions, to a new file in the
     * `logs` cache directory and returns it, or null when there is no log.
     */
    suspend fun export(): File?
}
