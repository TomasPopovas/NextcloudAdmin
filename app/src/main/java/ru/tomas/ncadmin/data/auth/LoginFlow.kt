package ru.tomas.ncadmin.data.auth

import ru.tomas.ncadmin.L
import ru.tomas.ncadmin.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import ru.tomas.ncadmin.data.api.obj
import ru.tomas.ncadmin.data.api.strOr
import java.io.IOException

/**
 * Nextcloud Login Flow v2:
 * https://docs.nextcloud.com/server/stable/developer_manual/client_apis/LoginFlow/index.html#login-flow-v2
 *
 * 1. POST {server}/index.php/login/v2  → { poll: { token, endpoint }, login: url }
 * 2. Открываем url в браузере, пользователь логинится (в т.ч. с 2FA) и подтверждает устройство.
 * 3. Опрашиваем POST endpoint с token= ; 404 — ещё не готово; 200 — { server, loginName, appPassword }.
 */
class LoginFlow(private val http: OkHttpClient) {

    data class Started(val loginUrl: String, val pollEndpoint: String, val token: String)
    data class Result(val server: String, val loginName: String, val appPassword: String)

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun start(serverUrl: String): Started = withContext(Dispatchers.IO) {
        val url = serverUrl.trimEnd('/') + "/index.php/login/v2"
        val req = Request.Builder()
            .url(url)
            .post(FormBody.Builder().build())
            .header("Accept", "application/json")
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException(L.s(R.string.err_login_start, resp.code))
            val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
            val poll = root["poll"].obj() ?: throw IOException(L.s(R.string.err_login_bad_response))
            Started(
                loginUrl = root.strOr("login"),
                pollEndpoint = poll.strOr("endpoint"),
                token = poll.strOr("token"),
            )
        }
    }

    /** Один опрос. Возвращает null, пока пользователь не завершил вход. */
    suspend fun pollOnce(started: Started): Result? = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(started.pollEndpoint)
            .post(FormBody.Builder().add("token", started.token).build())
            .header("Accept", "application/json")
            .build()
        http.newCall(req).execute().use { resp ->
            when {
                resp.code == 404 -> null
                !resp.isSuccessful -> throw IOException(L.s(R.string.err_login_poll, resp.code))
                else -> {
                    val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    Result(
                        server = root.strOr("server"),
                        loginName = root.strOr("loginName"),
                        appPassword = root.strOr("appPassword"),
                    )
                }
            }
        }
    }

    /**
     * Опрос до результата либо до отмены корутины.
     *
     * Пока пользователь входит в браузере, приложение в фоне, и на части устройств
     * (ограничение фоновых данных, файрвол, AdGuard, режим батареи) сеть ему в это время
     * недоступна. Поэтому сетевые ошибки не обрывают вход: опрос продолжается до истечения
     * срока токена (20 минут), а [wake] позволяет опросить сразу при возврате в приложение.
     */
    suspend fun poll(
        started: Started,
        wake: ReceiveChannel<Unit>? = null,
        intervalMs: Long = 2000,
        timeoutMs: Long = 20 * 60 * 1000,
    ): Result {
        val deadline = System.currentTimeMillis() + timeoutMs
        var lastError: IOException? = null
        while (System.currentTimeMillis() < deadline) {
            try {
                pollOnce(started)?.let { return it }
                lastError = null
            } catch (e: IOException) {
                lastError = e
            }
            if (wake != null) withTimeoutOrNull(intervalMs) { wake.receive() } else delay(intervalMs)
        }
        throw lastError ?: IOException(L.s(R.string.err_login_timeout))
    }
}
