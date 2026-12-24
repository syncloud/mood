package org.syncloud.mood.engine.spotify

import java.net.URLDecoder

object FormFields {

    fun parse(body: String): TokenForm {
        var form = TokenForm()
        for (pair in body.split('&')) {
            if (pair.isEmpty()) continue
            val value = URLDecoder.decode(pair.substringAfter('=', ""), "UTF-8")
            form = when (URLDecoder.decode(pair.substringBefore('='), "UTF-8")) {
                "grant_type" -> form.copy(grantType = value)
                "code" -> form.copy(code = value)
                "redirect_uri" -> form.copy(redirectUri = value)
                "code_verifier" -> form.copy(codeVerifier = value)
                "refresh_token" -> form.copy(refreshToken = value)
                "client_id" -> form.copy(clientId = value)
                else -> throw IllegalArgumentException("unexpected token form field in $body")
            }
        }
        return form
    }
}
