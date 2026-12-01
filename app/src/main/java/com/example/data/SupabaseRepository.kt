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

class SupabaseRepository {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val rawUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    private val rawAnonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    private fun validatedBaseUrl(): HttpUrl? {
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

    private fun Request.Builder.withSupabaseHeaders(prefer: String? = null): Request.Builder {
        header("apikey", rawAnonKey)
        header("Authorization", "Bearer $rawAnonKey")
        header("Accept", "application/json")
        if (prefer != null) {
            header("Prefer", prefer)
        }
        return this
    }

    suspend fun fetchPlayerBalance(playerId: String): Long? = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl() ?: return@withContext null
        if (!isConfigured()) return@withContext null

        val cleanId = playerId.trim()
        val requestUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/players")
            .addQueryParameter("select", "player_id,gold_balance")
            .addQueryParameter("player_id", "eq.$cleanId")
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
                val array = JSONArray(response.body?.string().orEmpty())
                if (array.length() > 0) {
                    array.getJSONObject(0).optLong("gold_balance", 0L)
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    suspend fun registerPlayerIfMissing(playerId: String): Boolean = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl() ?: return@withContext false
        if (!isConfigured()) return@withContext false

        val payload = JSONObject().apply {
            put("player_id", playerId.trim())
            put("gold_balance", 0)
        }

        val requestUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/players")
            .addQueryParameter("on_conflict", "player_id")
            .build()

        val request = Request.Builder()
            .url(requestUrl)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders(prefer = "resolution=ignore-duplicates,return=minimal")
            .build()

        runCatching {
            client.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun giveGoldById(targetPlayerId: String, amount: Long): Long? = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl() ?: return@withContext null
        if (!isConfigured()) return@withContext null

        val cleanId = targetPlayerId.trim()
        val rpcUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/rpc/give_gold_by_id")
            .build()

        val rpcPayload = JSONObject().apply {
            put("p_player_id", cleanId)
            put("p_amount", amount)
        }

        val rpcRequest = Request.Builder()
            .url(rpcUrl)
            .post(rpcPayload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders()
            .build()

        val rpcResult = runCatching {
            client.newCall(rpcRequest).execute().use { resp ->
                if (resp.isSuccessful) {
                    resp.body?.string()?.trim()?.toLongOrNull()
                } else {
                    null
                }
            }
        }.getOrNull()

        if (rpcResult != null) return@withContext rpcResult

        // Fallback to direct upsert if RPC function hasn't been added yet
        val current = fetchPlayerBalance(cleanId) ?: 0L
        val updated = (current + amount).coerceAtLeast(0L)
        val upsertPayload = JSONObject().apply {
            put("player_id", cleanId)
            put("gold_balance", updated)
        }
        val upsertUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/players")
            .addQueryParameter("on_conflict", "player_id")
            .build()
        val upsertReq = Request.Builder()
            .url(upsertUrl)
            .post(upsertPayload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders(prefer = "resolution=merge-duplicates,return=minimal")
            .build()

        runCatching {
            client.newCall(upsertReq).execute().use { if (it.isSuccessful) updated else null }
        }.getOrNull()
    }

    suspend fun fetchRemotePromos(): List<PromoCodeItem> = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl() ?: return@withContext emptyList()
        if (!isConfigured()) return@withContext emptyList()

        val requestUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/promo_codes")
            .addQueryParameter("select", "*")
            .addQueryParameter("is_active", "eq.true")
            .build()

        val request = Request.Builder()
            .url(requestUrl)
            .get()
            .withSupabaseHeaders()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                parsePromoList(response.body?.string().orEmpty())
            }
        }.getOrDefault(emptyList())
    }

    suspend fun upsertPromoCode(promo: PromoCodeItem): Boolean = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl() ?: return@withContext false
        if (!isConfigured()) return@withContext false

        val payload = JSONObject().apply {
            put("code", promo.code.trim())
            put("reward_type", promo.rewardType.name.lowercase())
            put("gold_amount", promo.goldAmount)
            put("discount_percent", if (promo.rewardType == PromoRewardType.DISCOUNT) promo.discountPercent else 1)
            put("max_uses", promo.maxUses)
            put("current_uses", promo.currentUses)
            put("is_active", true)
        }

        val requestUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/promo_codes")
            .addQueryParameter("on_conflict", "code")
            .build()

        val request = Request.Builder()
            .url(requestUrl)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders(prefer = "resolution=merge-duplicates,return=minimal")
            .build()

        runCatching {
            client.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun deletePromoCode(code: String): Boolean = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl() ?: return@withContext false
        if (!isConfigured()) return@withContext false

        val requestUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/promo_codes")
            .addQueryParameter("code", "eq.${code.trim()}")
            .build()

        val request = Request.Builder()
            .url(requestUrl)
            .delete()
            .withSupabaseHeaders(prefer = "return=minimal")
            .build()

        runCatching {
            client.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun submitOrder(
        item: DonatePackage,
        paymentMethod: PaymentMethod,
        gameId: String,
        appliedPromo: PromoCodeItem?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl()
        if (baseUrl == null || !isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase не настроен"))
        }

        val discount = if (appliedPromo?.rewardType == PromoRewardType.DISCOUNT) {
            appliedPromo.discountPercent
        } else {
            0
        }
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
                if (response.isSuccessful) Result.success(Unit)
                else Result.failure(IOException("Код ${response.code}"))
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
                    val code = obj.optString("code").trim()
                    val isActive = obj.optBoolean("is_active", true)
                    val goldAmount = obj.optLong("gold_amount", 0L)
                    val discount = obj.optInt("discount_percent", 0)
                    val rewardTypeStr = obj.optString("reward_type", "")
                    val rewardType = when {
                        rewardTypeStr.equals("gold", ignoreCase = true) || goldAmount > 0 -> PromoRewardType.GOLD
                        else -> PromoRewardType.DISCOUNT
                    }
                    val maxUses = if (!obj.isNull("max_uses")) obj.optInt("max_uses", 100) else 10000
                    val currentUses = obj.optInt("current_uses", 0)
                    if (isActive && code.isNotEmpty() && currentUses < maxUses) {
                        add(
                            PromoCodeItem(
                                code = code,
                                rewardType = rewardType,
                                goldAmount = goldAmount,
                                discountPercent = discount,
                                maxUses = maxUses,
                                currentUses = currentUses
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
