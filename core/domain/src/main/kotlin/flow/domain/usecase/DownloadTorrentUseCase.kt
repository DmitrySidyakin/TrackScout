package flow.domain.usecase

import flow.auth.api.TokenProvider
import flow.dispatchers.api.Dispatchers
import flow.downloads.api.DownloadService
import flow.network.data.NetworkApiRepository
import flow.network.dto.FileDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Downloads a .torrent file through the app's network stack, so it shares the auth cookie,
 * the user configured proxy and Cloudflare clearance with the rest of the app, then saves it.
 */
class DownloadTorrentUseCase @Inject constructor(
    private val networkApiRepository: NetworkApiRepository,
    private val downloadService: DownloadService,
    private val tokenProvider: TokenProvider,
    private val dispatchers: Dispatchers,
) {
    suspend operator fun invoke(id: String, title: String): String? {
        return withContext(dispatchers.default) {
            val file = try {
                networkApiRepository.getApi().download(tokenProvider.getToken(), id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            file?.takeIf(FileDto::isTorrent)?.let { torrent ->
                downloadService.saveTorrentFile(title, torrent.bytes)
            }
        }
    }
}

// A .torrent file is a bencoded dictionary; anything else is e.g. an HTML error page.
private fun FileDto.isTorrent(): Boolean = bytes.firstOrNull() == 'd'.code.toByte()
