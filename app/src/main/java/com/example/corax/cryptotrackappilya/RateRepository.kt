package com.example.corax.cryptotrackappilya

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class RateRepository(
    private val client: OkHttpClient = OkHttpClient()
) {

    suspend fun fetchPrice(crypto: String, fiat: String, apiKey: String): Double =
        withContext(Dispatchers.IO) {
            val url = "https://min-api.cryptocompare.com/data/price" +
                "?fsym=$crypto&tsyms=$fiat&api_key=$apiKey"
            val request = Request.Builder().url(url).get().build()
            val response = client.newCall(request).await()
            response.use {
                val body = it.body?.string().orEmpty()
                if (!it.isSuccessful) {
                    throw IOException("HTTP ${it.code}: $body")
                }
                val json = JSONObject(body)
                if (json.optString("Response") == "Error") {
                    throw IOException(json.optString("Message", "API error"))
                }
                if (!json.has(fiat)) {
                    throw IOException("Неожиданный ответ: $body")
                }
                json.getDouble(fiat)
            }
        }

    private suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!cont.isCancelled) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                cont.resume(response)
            }
        })
    }
}
