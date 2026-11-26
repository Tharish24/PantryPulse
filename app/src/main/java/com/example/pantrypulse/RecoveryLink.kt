package com.example.pantrypulse

import java.net.URI
import java.net.URLDecoder

/** Accept only this project's recovery proof; never navigate to a pasted URL. */
internal object RecoveryLink {
    fun tokenHash(value: String): String {
        val message = "Copy the full Reset password link from your email and paste it here."
        require(value.length <= 8192) { message }
        val uri = runCatching { URI(value.trim()) }.getOrNull()
        val expected = URI(BackendConfig.URL)
        require(uri != null && uri.scheme.equals("https", true) &&
            uri.host.equals(expected.host, true) && uri.port in listOf(-1, 443) &&
            uri.rawUserInfo == null && uri.path == "/auth/v1/verify" &&
            uri.rawFragment == null) { message }
        val query = runCatching {
            uri.rawQuery.orEmpty().split("&").map { field ->
                val pair = field.split("=", limit = 2)
                URLDecoder.decode(pair[0], "UTF-8") to
                    URLDecoder.decode(pair.getOrElse(1) { "" }, "UTF-8")
            }
        }.getOrElse { throw IllegalArgumentException(message) }
        require(query.count { it.first == "type" } == 1 &&
            query.single { it.first == "type" }.second == "recovery") { message }
        val tokens = query.filter { it.first == "token" || it.first == "token_hash" }
        require(tokens.size == 1 && tokens[0].second.matches(Regex("[A-Za-z0-9_-]{20,512}"))) { message }
        return tokens[0].second
    }
}
