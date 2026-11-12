package flow.logger.impl

import flow.logger.api.LogStore
import java.io.File
import javax.inject.Inject

internal class LogStoreImpl @Inject constructor() : LogStore {
    override val isEnabled: Boolean = false

    override suspend fun export(): File? = null
}
