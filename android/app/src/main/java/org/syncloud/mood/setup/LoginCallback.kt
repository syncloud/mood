package org.syncloud.mood.setup

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.syncloud.mood.refresh.RefreshScheduler

class LoginCallback(
    private val finisher: LoginFinisher,
    private val scheduler: RefreshScheduler,
    private val scope: CoroutineScope,
) {

    private val state = MutableStateFlow<LoginOutcome?>(null)
    private var handled: String? = null
    private var exchange: Job? = null

    val outcome: StateFlow<LoginOutcome?> = state.asStateFlow()

    fun handle(data: String?) {
        if (data != null && data == handled) return
        handled = data
        exchange?.cancel()
        state.value = null
        val redirect = data?.let(LoginRedirects::parse)
        when {
            data == null -> state.value = LoginOutcome(false, NO_DATA)
            redirect == null -> state.value = LoginOutcome(false, UNREADABLE)
            redirect.error.isNotBlank() -> state.value = LoginOutcome(false, redirect.error)
            redirect.code.isBlank() || redirect.state.isBlank() -> state.value = LoginOutcome(false, NO_CODE)
            else -> exchange = scope.launch { finish(redirect) }
        }
    }

    fun clear() {
        state.value = null
    }

    private suspend fun finish(redirect: LoginRedirect) {
        val result = try {
            if (finisher.finish(redirect.code, redirect.state)) {
                scheduler.runNow()
                LoginOutcome(true)
            } else {
                LoginOutcome(false, NOT_CONFIRMED)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoginOutcome(false, e.message ?: e.javaClass.simpleName)
        }
        currentCoroutineContext().ensureActive()
        state.value = result
    }

    companion object {
        const val NO_DATA = "The Spotify redirect carried no data"
        const val UNREADABLE = "The Spotify redirect could not be read"
        const val NO_CODE = "The Spotify redirect had no authorization code"
        const val NOT_CONFIRMED = "Spotify did not confirm the login"
    }
}
