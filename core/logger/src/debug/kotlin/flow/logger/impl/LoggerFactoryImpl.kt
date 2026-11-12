package flow.logger.impl

import flow.logger.api.Logger
import flow.logger.api.LoggerFactory
import javax.inject.Inject

class LoggerFactoryImpl @Inject internal constructor(
    private val logStore: LogStoreImpl,
) : LoggerFactory {
    override fun get(tag: String): Logger = LoggerImpl(tag, logStore)
}
