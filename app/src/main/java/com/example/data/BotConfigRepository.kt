package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.botConfigDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "holyproject_bot_config"
)

class BotConfigRepository(private val context: Context) {

    private object Keys {
        val SERVER_NAME = stringPreferencesKey("server_name")
        val SELLER_USERNAME = stringPreferencesKey("seller_username")
        val PROMO_CODES = stringPreferencesKey("promo_codes_serialized")
    }

    val configFlow: Flow<BotConfig> = context.botConfigDataStore.data.map { prefs ->
        val serverName = prefs[Keys.SERVER_NAME]?.takeIf { it.isNotBlank() } ?: "HolyProject"
        val seller = prefs[Keys.SELLER_USERNAME]?.takeIf { it.isNotBlank() } ?: "@westlucky"
        val rawPromos = prefs[Keys.PROMO_CODES]

        val promos = if (rawPromos == null) {
            listOf(PromoCodeItem("HOLY10", 10))
        } else {
            deserializePromos(rawPromos)
        }

        BotConfig(
            serverName = serverName,
            sellerUsername = seller,
            promoCodes = promos
        )
    }

    suspend fun saveSettings(
        serverName: String,
        sellerUsername: String
    ) {
        val normalizedSeller = sellerUsername.trim().let { raw ->
            when {
                raw.isBlank() -> "@westlucky"
                raw.startsWith("@") -> raw
                else -> "@$raw"
            }
        }
        context.botConfigDataStore.edit { prefs ->
            prefs[Keys.SERVER_NAME] = serverName.trim().ifBlank { "HolyProject" }
            prefs[Keys.SELLER_USERNAME] = normalizedSeller
        }
    }

    suspend fun savePromoCodes(promos: List<PromoCodeItem>) {
        context.botConfigDataStore.edit { prefs ->
            prefs[Keys.PROMO_CODES] = serializePromos(promos)
        }
    }

    private fun serializePromos(promos: List<PromoCodeItem>): String {
        return promos.joinToString(separator = ";") { "${it.code.uppercase()}:${it.discountPercent}" }
    }

    private fun deserializePromos(raw: String): List<PromoCodeItem> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val code = parts[0].trim().uppercase()
                val discount = parts[1].trim().toIntOrNull()
                if (code.isNotEmpty() && discount != null && discount in 1..90) {
                    PromoCodeItem(code, discount)
                } else {
                    null
                }
            } else {
                null
            }
        }
    }
}
