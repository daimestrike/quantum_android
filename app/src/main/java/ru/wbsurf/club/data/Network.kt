package ru.wbsurf.club.data

import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import ru.wbsurf.club.BuildConfig
import java.io.IOException
import java.util.concurrent.TimeUnit

val json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

/** Ошибка API с текстом для человека — сервер пишет его по-русски */
class ApiException(val code: String, override val message: String, val httpStatus: Int) : Exception(message)

/** Любой сбой запроса → понятное сообщение */
fun Throwable.toUserMessage(): String = when (this) {
    is ApiException -> message
    is IOException -> "Нет связи с сервером. Проверьте интернет."
    else -> "Что-то пошло не так. Попробуйте ещё раз."
}

/** Абсолютный адрес для относительных путей сервера (/api/mobile/v1/files/…) */
fun absoluteUrl(path: String?): String? = when {
    path.isNullOrBlank() -> null
    path.startsWith("http://") || path.startsWith("https://") -> path
    else -> BuildConfig.API_URL.trimEnd('/') + path
}

class Network(private val session: SessionStore) {
    private val baseUrl = BuildConfig.API_URL.trimEnd('/') + "/api/mobile/v1/"
    private val apiHost = BuildConfig.API_URL.toHttpUrl().host

    private val logging = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
    }

    /** Отдельный клиент без авторизации — только для обновления токена */
    private val plainApi: ClubApi = retrofit(
        OkHttpClient.Builder().addInterceptor(logging).connectTimeout(15, TimeUnit.SECONDS).build()
    )

    /** Токен ставим только на запросы к своему серверу — внешние картинки его не получают */
    private val authInterceptor = Interceptor { chain ->
        val req = chain.request()
        val token = session.accessToken
        if (token != null && req.url.host == apiHost && req.header("Authorization") == null) {
            chain.proceed(req.newBuilder().header("Authorization", "Bearer $token").build())
        } else chain.proceed(req)
    }

    /**
     * 401 → один раз обновляем токен и повторяем запрос. Не вышло — сессия
     * закончена, приложение покажет вход.
     */
    private val authenticator = object : Authenticator {
        override fun authenticate(route: Route?, response: Response): Request? {
            if (response.request.url.host != apiHost) return null
            if (response.priorResponse != null) return null
            synchronized(this) {
                val used = response.request.header("Authorization")?.removePrefix("Bearer ")
                val current = session.accessToken
                // Пока мы ждали, другой запрос уже обновил токен
                if (current != null && current != used) {
                    return response.request.newBuilder().header("Authorization", "Bearer $current").build()
                }
                val refresh = session.refreshToken ?: return null
                return try {
                    val tokens = kotlinx.coroutines.runBlocking { plainApi.refresh(RefreshBody(refresh)) }
                    session.saveBlocking(tokens)
                    response.request.newBuilder().header("Authorization", "Bearer ${tokens.accessToken}").build()
                } catch (e: HttpException) {
                    if (e.code() == 401) session.clearBlocking()
                    null
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    val okHttp: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(logging)
        .authenticator(authenticator)
        .connectTimeout(15, TimeUnit.SECONDS)
        // Ответ ИИ в чате может идти несколько секунд
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    val api: ClubApi = retrofit(okHttp)

    private fun retrofit(client: OkHttpClient): ClubApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ClubApi::class.java)
}

/** Выполнить запрос и превратить HTTP-ошибку в ApiException с текстом сервера */
suspend fun <T> apiCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: HttpException) {
    val body = e.response()?.errorBody()?.string()
    val info = body?.let { runCatching { json.decodeFromString(ApiErrorBody.serializer(), it).error }.getOrNull() }
    Result.failure(ApiException(info?.code ?: "http_${e.code()}", info?.message?.ifBlank { null } ?: "Ошибка сервера (${e.code()}).", e.code()))
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
