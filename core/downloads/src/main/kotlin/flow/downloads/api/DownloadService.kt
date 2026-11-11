package flow.downloads.api

interface DownloadService {
    /** Saves a downloaded .torrent file and returns its file URI, or null on failure. */
    suspend fun saveTorrentFile(title: String, bytes: ByteArray): String?
}
