package flow.downloads.impl

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import android.os.Environment.DIRECTORY_DOWNLOADS
import dagger.hilt.android.qualifiers.ApplicationContext
import flow.downloads.api.DownloadService
import java.io.File
import javax.inject.Inject

/**
 * Saves .torrent files to the public Downloads directory.
 *
 * Falls back to the app's own external Downloads directory when the public one isn't writable
 * (e.g. Android 10 scoped storage or a missing storage permission on older versions).
 */
class DownloadServiceImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : DownloadService {

    override suspend fun saveTorrentFile(title: String, bytes: ByteArray): String? {
        val fileName = buildValidFatFilename(title.plus(".torrent"))
        return destinationDirs().firstNotNullOfOrNull { dir ->
            runCatching { save(dir, fileName, bytes) }.getOrNull()
        }
    }

    @Suppress("DEPRECATION")
    private fun destinationDirs(): List<File> = listOfNotNull(
        Environment.getExternalStoragePublicDirectory(DIRECTORY_DOWNLOADS),
        context.getExternalFilesDir(DIRECTORY_DOWNLOADS),
    )

    private fun save(dir: File, fileName: String, bytes: ByteArray): String {
        dir.mkdirs()
        val file = File(dir, fileName)
        file.writeBytes(bytes)
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
        return file.toURI().toString()
    }
}
