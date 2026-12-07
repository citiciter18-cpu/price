package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.random.Random

private val Context.botConfigDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "holyproject_player_store"
)

class BotConfigRepository(private val context: Context) {

    private object Keys {
        val PLAYER_ID = stringPreferencesKey("current_player_id")
        val PLAYERS_BALANCES = stringPreferencesKey("players_balances_v2")
        val PROMO_CODES = stringPreferencesKey("promo_codes_v2")
        val REDEEMED_CODES = stringPreferencesKey("redeemed_codes_v2")
        val SELECTED_THEME = stringPreferencesKey("selected_color_theme")
    }

    val configFlow: Flow<BotConfig> = context.botConfigDataStore.data.map { prefs ->
        val playerId = prefs[Keys.PLAYER_ID]?.takeIf { it.isNotBlank() } ?: "10482915"
        val rawPlayers = prefs[Keys.PLAYERS_BALANCES]
        val playersMap = deserializePlayers(rawPlayers).toMutableMap().apply {
            putIfAbsent(playerId, 0L)
        }
        val promos = deserializePromos(prefs[Keys.PROMO_CODES])
        val redeemed = prefs[Keys.REDEEMED_CODES]
            ?.split(";")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()
        val theme = prefs[Keys.SELECTED_THEME]
            ?.let { name -> runCatching { AppColorTheme.valueOf(name) }.getOrNull() }
            ?: AppColorTheme.GOLD

        BotConfig(
            serverName = "StandWorm",
            sellerUsername = "@StandWormtehbot",
            currentPlayerId = playerId,
            players = playersMap,
            promoCodes = promos,
            redeemedByPlayer = redeemed,
            selectedTheme = theme
        )
    }

    suspend fun ensurePlayerIdInitialized(): String {
        var assignedId = ""
        context.botConfigDataStore.edit { prefs ->
            val existing = prefs[Keys.PLAYER_ID]
            if (existing.isNullOrBlank()) {
                val generated = Random.nextInt(10_000_000, 99_999_999).toString()
                prefs[Keys.PLAYER_ID] = generated
                val players = deserializePlayers(prefs[Keys.PLAYERS_BALANCES]).toMutableMap()
                players.putIfAbsent(generated, 0L)
                prefs[Keys.PLAYERS_BALANCES] = serializePlayers(players)
                assignedId = generated
            } else {
                assignedId = existing
            }
        }
        return assignedId
    }

    suspend fun addGoldToPlayer(targetPlayerId: String, amount: Long): Long {
        val cleanId = targetPlayerId.trim()
        var newBalance = 0L
        context.botConfigDataStore.edit { prefs ->
            val players = deserializePlayers(prefs[Keys.PLAYERS_BALANCES]).toMutableMap()
            val current = players[cleanId] ?: 0L
            newBalance = (current + amount).coerceAtLeast(0L)
            players[cleanId] = newBalance
            prefs[Keys.PLAYERS_BALANCES] = serializePlayers(players)
        }
        return newBalance
    }

    suspend fun setPlayerBalance(targetPlayerId: String, exactBalance: Long) {
        val cleanId = targetPlayerId.trim()
        context.botConfigDataStore.edit { prefs ->
            val players = deserializePlayers(prefs[Keys.PLAYERS_BALANCES]).toMutableMap()
            players[cleanId] = exactBalance.coerceAtLeast(0L)
            prefs[Keys.PLAYERS_BALANCES] = serializePlayers(players)
        }
    }

    suspend fun savePromoCodes(promos: List<PromoCodeItem>) {
        context.botConfigDataStore.edit { prefs ->
            prefs[Keys.PROMO_CODES] = serializePromos(promos)
        }
    }

    suspend fun saveTheme(theme: AppColorTheme) {
        context.botConfigDataStore.edit { prefs ->
            prefs[Keys.SELECTED_THEME] = theme.name
        }
    }

    suspend fun markPromoRedeemed(playerId: String, code: String) {
        val key = "${playerId.trim()}:${code.trim().uppercase()}"
        context.botConfigDataStore.edit { prefs ->
            val current = prefs[Keys.REDEEMED_CODES]
                ?.split(";")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.add(key)
            prefs[Keys.REDEEMED_CODES] = current.joinToString(";")
        }
    }

    private fun serializePlayers(players: Map<String, Long>): String {
        return players.entries.joinToString(";") { "${it.key}=${it.value}" }
    }

    private fun deserializePlayers(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, Long>()
        raw.split(";").forEach { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val id = parts[0].trim()
                val bal = parts[1].trim().toLongOrNull()
                if (id.isNotEmpty() && bal != null) {
                    result[id] = bal
                }
            }
        }
        return result
    }

    private fun serializePromos(promos: List<PromoCodeItem>): String {
        return promos.joinToString(";") { p ->
            val safeCode = p.code.replace(";", "").replace("|", "").trim()
            "$safeCode|${p.rewardType.name}|${p.goldAmount}|${p.discountPercent}|${p.maxUses}|${p.currentUses}"
        }
    }

    private fun deserializePromos(raw: String?): List<PromoCodeItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size == 6) {
                val code = parts[0].trim()
                val type = runCatching { PromoRewardType.valueOf(parts[1]) }.getOrNull()
                val gold = parts[2].toLongOrNull() ?: 0L
                val discount = parts[3].toIntOrNull() ?: 0
                val maxUses = parts[4].toIntOrNull() ?: 100
                val currentUses = parts[5].toIntOrNull() ?: 0
                if (code.isNotEmpty() && type != null) {
                    PromoCodeItem(
                        code = code,
                        rewardType = type,
                        goldAmount = gold,
                        discountPercent = discount,
                        maxUses = maxUses,
                        currentUses = currentUses
                    )
                } else {
                    null
                }
            } else {
                null
            }
        }
    }
}
