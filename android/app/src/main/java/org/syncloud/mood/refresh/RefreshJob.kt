package org.syncloud.mood.refresh

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.host.EngineUnavailableException

class RefreshJob(
    private val loggedIn: suspend () -> Boolean,
    private val refresher: Refresher,
    private val log: EngineLog,
) {

    suspend fun run(attempt: Int, whileRefreshing: suspend () -> Unit): RefreshResult {
        val connected = try {
            loggedIn()
        } catch (e: CancellationException) {
            throw e
        } catch (e: EngineUnavailableException) {
            log.warn("refresh: engine unavailable", "error", e)
            return RefreshResult.FAILURE
        } catch (e: Exception) {
            log.warn("refresh: status failed", "attempt", attempt, "error", e)
            return retryOrFail(attempt)
        }
        if (!connected) return RefreshResult.SUCCESS
        return coroutineScope {
            val progress = launch { whileRefreshing() }
            try {
                refresher.refresh()
                RefreshResult.SUCCESS
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.warn("refresh: failed", "attempt", attempt, "error", e)
                retryOrFail(attempt)
            } finally {
                progress.cancel()
            }
        }
    }

    private fun retryOrFail(attempt: Int): RefreshResult =
        if (attempt + 1 < MAX_ATTEMPTS) RefreshResult.RETRY else RefreshResult.FAILURE

    private companion object {
        const val MAX_ATTEMPTS = 3
    }
}
