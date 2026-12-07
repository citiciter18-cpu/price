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

data class RemoteRedeemResult(
    val ok: Boolean,
    val error: String? = null,
    val code: String = "",
    val rewardType: PromoRewardType = PromoRewardType.GOLD,
    val goldAmount: Long = 0L,
    val discountPercent: Int = 0,
    val newBalance: Long = 0L
)

class SupabaseRepository {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val rawUrl: String
        get() = BuildConfig.SUPABASE_URL
            .trim()
            .trim('"', '\'')
            .trim()
            .trimEnd('/')

    private val rawAnonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY
            .trim()
            .trim('"', '\'')
            .trim()

    private fun validatedBaseUrl(): HttpUrl? {
        val candidate = rawUrl
        if (candidate.isBlank() || candidate.contains("YOUR_PROJECT", ignoreCase = true)) {
            return null
        }
        val normalized = if (candidate.startsWith("https://", ignoreCase = true)) {
            candidate
        } else if (!candidate.contains("://")) {
            "https://$candidate"
        } else {
            return null
        }
        val parsed = normalized.toHttpUrlOrNull() ?: return null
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

    suspend fun fetchAllPlayers(): Map<String, Long> = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl() ?: return@withContext emptyMap()
        if (!isConfigured()) return@withContext emptyMap()

        val requestUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/players")
            .addQueryParameter("select", "player_id,gold_balance")
            .addQueryParameter("limit", "100")
            .build()

        val request = Request.Builder()
            .url(requestUrl)
            .get()
            .withSupabaseHeaders()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyMap()
                val array = JSONArray(response.body?.string().orEmpty())
                val result = LinkedHashMap<String, Long>()
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("player_id").trim()
                    if (id.isNotEmpty()) {
                        result[id] = obj.optLong("gold_balance", 0L)
                    }
                }
                result
            }
        }.getOrDefault(emptyMap())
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

    suspend fun giveGoldById(targetPlayerId: String, amount: Long): Result<Long> = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl()
            ?: return@withContext Result.failure(IllegalStateException("Supabase не настроен"))
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase не настроен"))
        }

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

        try {
            client.newCall(rpcRequest).execute().use { resp ->
                val body = resp.body?.string().orEmpty().trim()
                if (resp.isSuccessful) {
                    val parsed = body.removeSurrounding("\"").toLongOrNull()
                    if (parsed != null) return@withContext Result.success(parsed)
                }
            }
        } catch (_: IOException) {
            // Fall through to direct table upsert fallback
        }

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

        try {
            client.newCall(upsertReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    Result.success(updated)
                } else {
                    val body = resp.body?.string().orEmpty()
                    Result.failure(IOException("HTTP ${resp.code}: ${extractErrorMessage(body)}"))
                }
            }
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    suspend fun redeemPromoCodeRpc(playerId: String, rawCode: String): Result<RemoteRedeemResult?> = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl()
            ?: return@withContext Result.failure(IllegalStateException("Supabase не настроен"))
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase не настроен"))
        }

        val rpcUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/rpc/redeem_promo_code")
            .build()

        val payload = JSONObject().apply {
            put("p_player_id", playerId.trim())
            put("p_code", rawCode.trim())
        }

        val request = Request.Builder()
            .url(rpcUrl)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders()
            .build()

        try {
            client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.code == 404) {
                    // RPC not yet installed — caller can fall back to direct REST tables
                    return@withContext Result.success(null)
                }
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IOException("HTTP ${resp.code}: ${extractErrorMessage(body)}"))
                }
                val obj = JSONObject(body)
                val ok = obj.optBoolean("ok", false)
                val rewardTypeStr = obj.optString("reward_type", "gold")
                val rewardType = if (rewardTypeStr.equals("discount", ignoreCase = true)) {
                    PromoRewardType.DISCOUNT
                } else {
                    PromoRewardType.GOLD
                }
                Result.success(
                    RemoteRedeemResult(
                        ok = ok,
                        error = obj.optString("error").takeIf { it.isNotBlank() },
                        code = obj.optString("code", rawCode.trim()),
                        rewardType = rewardType,
                        goldAmount = obj.optLong("gold_amount", 0L),
                        discountPercent = obj.optInt("discount_percent", 0),
                        newBalance = obj.optLong("new_balance", 0L)
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchRemotePromos(): Result<List<PromoCodeItem>> = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl()
            ?: return@withContext Result.failure(IllegalStateException("Supabase не настроен"))
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase не настроен"))
        }

        val requestUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/promo_codes")
            .addQueryParameter("select", "*")
            .build()

        val request = Request.Builder()
            .url(requestUrl)
            .get()
            .withSupabaseHeaders()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException("HTTP ${response.code}: ${extractErrorMessage(body)}"))
                }
                Result.success(parsePromoList(body))
            }
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    suspend fun fetchRemotePromoByCode(rawCode: String): Result<PromoCodeItem?> = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl()
            ?: return@withContext Result.failure(IllegalStateException("Supabase не настроен"))
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase не настроен"))
        }

        val cleanCode = rawCode.trim()
        val requestUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/promo_codes")
            .addQueryParameter("select", "*")
            .addQueryParameter("code", "ilike.$cleanCode")
            .addQueryParameter("limit", "1")
            .build()

        val request = Request.Builder()
            .url(requestUrl)
            .get()
            .withSupabaseHeaders()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException("HTTP ${response.code}: ${extractErrorMessage(body)}"))
                }
                val parsed = parsePromoList(body)
                Result.success(parsed.firstOrNull { it.code.equals(cleanCode, ignoreCase = true) })
            }
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    suspend fun upsertPromoCode(promo: PromoCodeItem): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl()
            ?: return@withContext Result.failure(IllegalStateException("Supabase не настроен"))
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase не настроен"))
        }

        // 1. Try atomic RPC function first
        val rpcUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/rpc/create_or_update_promo")
            .build()
        val rpcPayload = JSONObject().apply {
            put("p_code", promo.code.trim())
            put("p_reward_type", promo.rewardType.name.lowercase())
            put("p_gold_amount", promo.goldAmount)
            put("p_discount_percent", promo.discountPercent)
            put("p_max_uses", promo.maxUses)
        }
        val rpcReq = Request.Builder()
            .url(rpcUrl)
            .post(rpcPayload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders()
            .build()

        try {
            client.newCall(rpcReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val obj = runCatching { JSONObject(body) }.getOrNull()
                    if (obj == null || obj.optBoolean("ok", true)) {
                        return@withContext Result.success(Unit)
                    } else {
                        return@withContext Result.failure(IOException(obj.optString("error", "Ошибка создания промокода")))
                    }
                }
            }
        } catch (_: IOException) {
            // Fall through to direct REST upsert
        }

        // 2. Fallback to direct table upsert
        val payload = JSONObject().apply {
            put("code", promo.code.trim())
            put("reward_type", promo.rewardType.name.lowercase())
            put("gold_amount", promo.goldAmount)
            put("discount_percent", if (promo.rewardType == PromoRewardType.DISCOUNT) promo.discountPercent else 0)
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

        try {
            client.newCall(request).execute().use { resp ->
                if (resp.isSuccessful) {
                    Result.success(Unit)
                } else {
                    val body = resp.body?.string().orEmpty()
                    Result.failure(IOException("HTTP ${resp.code}: ${extractErrorMessage(body)}"))
                }
            }
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    suspend fun updatePromoUses(exactCode: String, newUses: Int): Boolean = withContext(Dispatchers.IO) {
        val baseUrl = validatedBaseUrl() ?: return@withContext false
        if (!isConfigured()) return@withContext false

        val payload = JSONObject().apply {
            put("current_uses", newUses)
        }

        val requestUrl = baseUrl.newBuilder()
            .addPathSegments("rest/v1/promo_codes")
            .addQueryParameter("code", "eq.${exactCode.trim()}")
            .build()

        val request = Request.Builder()
            .url(requestUrl)
            .patch(payload.toString().toRequestBody(jsonMediaType))
            .withSupabaseHeaders(prefer = "return=minimal")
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

        val payload = JSONObject().apply {
            put("telegram_username", "android_app")
            put("game_id", gameId.trim().ifBlank { JSONObject.NULL })
            put("item_title", item.title)
            put("payment_method", "rub")
            put("amount_rub", finalRub)
            put("amount_stars", 0)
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

    private fun extractErrorMessage(body: String): String {
        if (body.isBlank()) return "ошибка сервера"
        return runCatching {
            val obj = JSONObject(body)
            obj.optString("message").ifBlank { obj.optString("error").ifBlank { body.take(140) } }
        }.getOrDefault(body.take(140))
    }

    private fun parsePromoList(json: String): List<PromoCodeItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val code = obj.optString("code").trim()
                    val isActive = if (obj.has("is_active") && !obj.isNull("is_active")) {
                        obj.optBoolean("is_active", true)
                    } else {
                        true
                    }
                    val goldAmount = obj.optLong("gold_amount", 0L)
                    val discount = obj.optInt("discount_percent", 0)
                    val rewardTypeStr = obj.optString("reward_type", "")
                    val rewardType = when {
                        rewardTypeStr.equals("gold", ignoreCase = true) || goldAmount > 0 -> PromoRewardType.GOLD
                        else -> PromoRewardType.DISCOUNT
                    }
                    val maxUses = if (obj.has("max_uses") && !obj.isNull("max_uses")) {
                        obj.optInt("max_uses", 100)
                    } else {
                        10_000
                    }
                    val currentUses = obj.optInt("current_uses", 0)
                    if (isActive && code.isNotEmpty()) {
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
