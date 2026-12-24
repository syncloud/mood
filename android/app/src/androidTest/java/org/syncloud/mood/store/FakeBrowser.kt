package org.syncloud.mood.store

import android.content.Context
import android.content.Intent
import android.net.Uri
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.BlockingQueue
import java.util.concurrent.TimeUnit

class FakeBrowser(private val opened: BlockingQueue<String>, private val http: OkHttpClient, private val context: Context) {

    fun followNextLink(timeoutSeconds: Long): String {
        val link = opened.poll(timeoutSeconds, TimeUnit.SECONDS) ?: throw AssertionError("the app opened no web page in $timeoutSeconds s")
        val location = http.newCall(Request.Builder().url(link).build()).execute().use { reply ->
            if (reply.code != 302) throw AssertionError("$link answered ${reply.code} instead of a redirect")
            reply.header("Location") ?: throw AssertionError("$link redirected nowhere")
        }
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(location)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return link
    }
}
