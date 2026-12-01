package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed class SupabaseStatus {
    data object NotConfigured : SupabaseStatus()
    data object Checking : SupabaseStatus()
    data class Connected(val host: String, val syncedPromoCount: Int) : SupabaseStatus()
    data class NeedsSchema(val host: String, val detail: String) : SupabaseStatus()
    data class Error(val message: String) : SupabaseStatus()
}

data class SupabaseSyncResult(
    val status: SupabaseStatus,
    val remotePromos: List<PromoCodeItem> = emptyList()
)

class SupabaseRepository {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    val rawUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val rawAnonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    fun validatedBaseUrl(): HttpUrl? {
        val candidate = rawUrl
        if (candidate.isBlank() || candidate.contains("YOUR_PROJECT", ignoreCase = true)) {
            return null
        }
        val parsed = candidate.toHttpUrlOrNull() ?: return null
        if (parsed.scheme != "https") return null
        val host = parsed.host.lowercase()
        if (
            host == "localhost" ||
            host.startsWith("127.") ||
            host.startsWith("10.") ||
            host.startsWith("192.168.") ||
            host.startsWith("169.254.") ||
            host.endsWith(".local")
        ) {
            return null
        }
        return parsed
    }

    fun isConfigured(): Boolean {
        return validatedBaseUrl() != null &&
            rawAnonKey.isNotBlank() &&
            !rawAnonKey.contains("YOUR_SUPABASE", ignoreCase = true)
    }

    fun maskedHost(): String {
        return validatedBaseUrl()?.host ?: "Не задано в Secrets"
    }

    private fun Request.Builder.withSupabaseHeaders(prefer: String? = null): Request.Builder {
        header("apikey", rawAnonKey)
        header("Authorization", "Bearer $rawAnonKey")
        header("Accept", "application/json")
        if (prefer != null) {
            header("Prefer", prefer)
        }
        return this
    }

    suspend fun testAndFetchPromos(): SupabaseSyncResult = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl()
        if (baseUrl == null || !isConfigured()) {
            return@withContext SupabaseSyncResult(SupabaseStatus.NotConfigured)
        }

        val requestUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/promo_codes")
            .addQueryParameter("select", "code,discount_percent,max_uses,current_uses,is_active")
            .addQueryParameter("is_active", "eq.true")
            .addQueryParameter("order", "created_at.desc")
            .build()

        val request = Request.Builder()
            .url(requestUrl)
            .get()
            .withSupabaseHeaders()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                when {
                    response.isSuccessful -> {
                        val promos = parsePromoList(bodyStr)
                        SupabaseSyncResult(
                            status = SupabaseStatus.Connected(
                                host = baseUrl.host,
                                syncedPromoCount = promos.size
                            ),
                            remotePromos = promos
                        )
                    }
                    response.code == 404 || bodyStr.contains("PGRST205") || bodyStr.contains("does not exist") -> {
                        SupabaseSyncResult(
                            status = SupabaseStatus.NeedsSchema(
                                host = baseUrl.host,
                                detail = "Выполните скрипт supabase.sql в SQL Editor проекта Supabase"
                            )
                        )
                    }
                    response.code == 401 || response.code == 403 -> {
                        SupabaseSyncResult(
                            status = SupabaseStatus.Error(
                                "Ключ SUPABASE_ANON_KEY отклонён сервером (код ${response.code})"
                            )
                        )
                    }
                    else -> {
                        SupabaseSyncResult(
                            status = SupabaseStatus.Error("Ошибка ответа Supabase: код ${response.code}")
                        )
                    }
                }
            }
        } catch (_: IOException) {
            SupabaseSyncResult(
                status = SupabaseStatus.Error("Нет соединения с Supabase — проверьте сеть или SUPABASE_URL")
            )
        }
    }

    suspend fun validatePromoCode(rawCode: String): PromoCodeItem? = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl() ?: return@withContext null
        if (!isConfigured()) return@withContext null

        val sanitizedCode = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        if (sanitizedCode.length < 2) return@withContext null

        val requestUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/promo_codes")
            .addQueryParameter("select", "code,discount_percent,max_uses,current_uses,is_active")
            .addQueryParameter("code", "eq.$sanitizedCode")
            .addQueryParameter("is_active", "eq.true")
            .addQueryParameter("limit", "1")
            .build()

        val request = Request.Builder()
            .url(requestUrl)
            .get()
            .withSupabaseHeaders()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                parsePromoList(body).firstOrNull()
            }
        }.getOrNull()
    }

    suspend fun submitOrder(
        item: DonatePackage,
        paymentMethod: PaymentMethod,
        gameId: String,
        appliedPromo: PromoCodeItem?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl()
        if (baseUrl == null || !isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase не настроен в Secrets"))
        }

        val discount = appliedPromo?.discountPercent ?: 0
        val finalRub = calculateDiscountedPrice(item.priceRub, discount)
        val finalStars = calculateDiscountedPrice(item.priceStars, discount)

        val payload = JSONObject().apply {
            put("telegram_username", "android_app")
            put("game_id", gameId.trim().ifBlank { JSONObject.NULL })
            put("item_title", item.title)
            put("payment_method", if (paymentMethod == PaymentMethod.RUB) "rub" else "stars")
            put("amount_rub", finalRub)
            put("amount_stars", finalStars)
            put("promo_code", appliedPromo?.code ?: JSONObject.NULL)
            put("status", "pending")
        }

        val requestUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/orders")
            .build()

        val request = Request.Builder()
            .url(requestUrl)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders(prefer = "return=minimal")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(Unit)
                } else {
                    Result.failure(IOException("Supabase вернул код ${response.code}"))
                }
            }
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    private fun parsePromoList(json: String): List<PromoCodeItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val code = obj.optString("code").trim().uppercase()
                    val discount = obj.optInt("discount_percent", -1)
                    val isActive = obj.optBoolean("is_active", true)
                    val hasMax = !obj.isNull("max_uses")
                    val maxUses = if (hasMax) obj.optInt("max_uses", 0) else Int.MAX_VALUE
                    val currentUses = obj.optInt("current_uses", 0)
                    if (isActive && code.length >= 2 && discount in 1..90 && currentUses < maxUses) {
                        add(PromoCodeItem(code = code, discountPercent = discount))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
