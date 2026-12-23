package org.syncloud.mood.player

import com.spotify.android.appremote.api.error.AuthenticationFailedException
import com.spotify.android.appremote.api.error.CouldNotFindSpotifyApp
import com.spotify.android.appremote.api.error.NotLoggedInException
import com.spotify.android.appremote.api.error.UserNotAuthorizedException

enum class ConnectionProblem(
    val needsUser: Boolean,
    val retry: Boolean,
    val state: ConnectionState = ConnectionState.FAILED,
) {
    NO_CLIENT_ID(needsUser = true, retry = false),
    NOT_INSTALLED(needsUser = true, retry = true),
    NOT_LOGGED_IN(needsUser = true, retry = true),
    NOT_APPROVED(needsUser = true, retry = false, state = ConnectionState.DISCONNECTED),
    APPROVAL_CANCELLED(needsUser = true, retry = false),
    APPROVAL_REJECTED(needsUser = true, retry = false),
    NO_ANSWER(needsUser = false, retry = true),
    LOST(needsUser = false, retry = true);

    companion object {
        private const val EXPLICIT_AUTHORIZATION = "explicit user authorization is required"
        private const val MAX_CAUSES = 5

        fun of(error: Throwable): ConnectionProblem {
            val chain = generateSequence(error) { it.cause }.take(MAX_CAUSES).toList()
            return when {
                chain.any { it is CouldNotFindSpotifyApp } -> NOT_INSTALLED
                chain.any { it is NotLoggedInException } -> NOT_LOGGED_IN
                chain.any { it is UserNotAuthorizedException || it.message.orEmpty().contains(EXPLICIT_AUTHORIZATION, ignoreCase = true) } -> NOT_APPROVED
                chain.any { it is AuthenticationFailedException } -> APPROVAL_REJECTED
                else -> LOST
            }
        }
    }
}
