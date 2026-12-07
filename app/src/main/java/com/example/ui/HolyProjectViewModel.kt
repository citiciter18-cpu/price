package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminLogEntry
import com.example.data.AppDestination
import com.example.data.BotConfig
import com.example.data.BotConfigRepository
import com.example.data.DonatePackage
import com.example.data.PromoCodeItem
import com.example.data.PromoRewardType
import com.example.data.SupabaseRepository
import com.example.data.formatGoldNumber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PromoFeedback(
    val message: String,
    val isError: Boolean = false
)

data class HolyUiState(
    val currentDestination: AppDestination = AppDestination.STORE,
    val selectedPackage: DonatePackage? = null,
    val config: BotConfig = BotConfig(),
    val isCloudConnected: Boolean = false,
    val isAdminConsoleOpen: Boolean = false,
    val promoFeedback: PromoFeedback? = null,
    val adminLogs: List<AdminLogEntry> = emptyList(),
    val isSubmittingOrder: Boolean = false
)

class HolyProjectViewModel(application: Application) : AndroidViewModel(application) {

    private companion object {
        val ADMIN_CONSOLE_PROMOS = setOf("HolyProjectDHDJE", "StandWormDHDJE")
    }

    private val repository = BotConfigRepository(application.applicationContext)
    private val supabase = SupabaseRepository()

    private val destinationFlow = MutableStateFlow(AppDestination.STORE)
    private val selectedPackageFlow = MutableStateFlow<DonatePackage?>(null)
    private val adminOpenFlow = MutableStateFlow(false)
    private val promoFeedbackFlow = MutableStateFlow<PromoFeedback?>(null)
    private val submittingOrderFlow = MutableStateFlow(false)
    private val adminLogsFlow = MutableStateFlow(
        listOf(
            AdminLogEntry("Админ-консоль StandWorm готова. Введите /help для списка команд.")
        )
    )

    val uiState: StateFlow<HolyUiState> = combine(
        repository.configFlow,
        combine(destinationFlow, selectedPackageFlow) { d, p -> Pair(d, p) },
        combine(adminOpenFlow, promoFeedbackFlow, adminLogsFlow, submittingOrderFlow) { admin, feedback, logs, sub ->
            AdminBundle(admin, feedback, logs, sub)
        }
    ) { config, nav, adminBundle ->
        HolyUiState(
            currentDestination = nav.first,
            selectedPackage = nav.second,
            config = config,
            isCloudConnected = supabase.isConfigured(),
            isAdminConsoleOpen = adminBundle.isAdminOpen,
            promoFeedback = adminBundle.feedback,
            adminLogs = adminBundle.logs,
            isSubmittingOrder = adminBundle.isSubmitting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HolyUiState(isCloudConnected = supabase.isConfigured())
    )

    init {
        viewModelScope.launch {
            val playerId = repository.ensurePlayerIdInitialized()
            syncFromSupabase(playerId, includeAllPlayers = false)
        }
    }

    private suspend fun syncFromSupabase(playerId: String, includeAllPlayers: Boolean): List<PromoCodeItem> {
        if (!supabase.isConfigured()) return uiState.value.config.promoCodes
        supabase.registerPlayerIfMissing(playerId)
        val remoteBalance = supabase.fetchPlayerBalance(playerId)
        if (remoteBalance != null) {
            repository.setPlayerBalance(playerId, remoteBalance)
        }
        if (includeAllPlayers) {
            val allPlayers = supabase.fetchAllPlayers()
            allPlayers.forEach { (pid, bal) ->
                repository.setPlayerBalance(pid, bal)
            }
        }
        val remoteResult = supabase.fetchRemotePromos()
        val remotePromos = remoteResult.getOrNull()
        if (remotePromos != null) {
            repository.savePromoCodes(remotePromos)
            return remotePromos
        }
        return uiState.value.config.promoCodes
    }

    fun refreshPlayerBalance() {
        val playerId = uiState.value.config.currentPlayerId
        val isAdmin = adminOpenFlow.value
        viewModelScope.launch {
            syncFromSupabase(playerId, includeAllPlayers = isAdmin)
        }
    }

    fun selectDestination(destination: AppDestination) {
        destinationFlow.value = destination
        refreshPlayerBalance()
    }

    fun selectTheme(theme: com.example.data.AppColorTheme) {
        viewModelScope.launch {
            repository.saveTheme(theme)
        }
    }

    fun openOrderSheet(donatePackage: DonatePackage) {
        selectedPackageFlow.value = donatePackage
    }

    fun dismissOrderSheet() {
        selectedPackageFlow.value = null
    }

    fun closeAdminConsole() {
        adminOpenFlow.value = false
    }

    fun clearPromoFeedback() {
        promoFeedbackFlow.value = null
    }

    fun activatePromoCode(rawInput: String) {
        val code = rawInput.trim()
        if (code.isEmpty()) {
            promoFeedbackFlow.value = PromoFeedback("Введите промокод", isError = true)
            return
        }

        if (ADMIN_CONSOLE_PROMOS.any { it.equals(code, ignoreCase = true) }) {
            adminOpenFlow.value = true
            promoFeedbackFlow.value = PromoFeedback("Доступ открыт: Админ-консоль StandWorm")
            val cloudText = if (supabase.isConfigured()) {
                "Облако Supabase подключено — промокоды и выдача голды работают на всех аккаунтах."
            } else {
                "ВНИМАНИЕ: Supabase не настроен — проверьте SUPABASE_URL и SUPABASE_ANON_KEY в Secrets."
            }
            appendLog("Админ-консоль активирована. Текущий ID: ${uiState.value.config.currentPlayerId}", isSuccess = true)
            appendLog(cloudText, isError = !supabase.isConfigured(), isSuccess = supabase.isConfigured())
            viewModelScope.launch {
                syncFromSupabase(uiState.value.config.currentPlayerId, includeAllPlayers = true)
            }
            return
        }

        viewModelScope.launch {
            val config = uiState.value.config

            if (supabase.isConfigured()) {
                promoFeedbackFlow.value = PromoFeedback("Проверяем промокод в облаке...")
                val rpcResult = supabase.redeemPromoCodeRpc(config.currentPlayerId, code)
                val rpcPayload = rpcResult.getOrNull()
                if (rpcPayload != null) {
                    if (!rpcPayload.ok) {
                        promoFeedbackFlow.value = PromoFeedback(
                            rpcPayload.error ?: "Промокод не найден или истёк",
                            isError = true
                        )
                        return@launch
                    }
                    repository.markPromoRedeemed(config.currentPlayerId, rpcPayload.code)
                    if (rpcPayload.rewardType == PromoRewardType.GOLD) {
                        repository.setPlayerBalance(config.currentPlayerId, rpcPayload.newBalance)
                        promoFeedbackFlow.value = PromoFeedback(
                            "Промокод ${rpcPayload.code} активирован: +${formatGoldNumber(rpcPayload.goldAmount)} G (Баланс: ${formatGoldNumber(rpcPayload.newBalance)} G)"
                        )
                    } else {
                        promoFeedbackFlow.value = PromoFeedback(
                            "Промокод ${rpcPayload.code} на скидку -${rpcPayload.discountPercent}% активен. Введите его при оформлении в магазине."
                        )
                    }
                    syncFromSupabase(config.currentPlayerId, includeAllPlayers = adminOpenFlow.value)
                    return@launch
                }
            }

            // Fallback when RPC function isn't installed or offline mode
            var effectivePromos = config.promoCodes
            var directRemoteMatch: PromoCodeItem? = null
            var remoteErrorMsg: String? = null

            if (supabase.isConfigured()) {
                val directResult = supabase.fetchRemotePromoByCode(code)
                directRemoteMatch = directResult.getOrNull()
                if (directResult.isFailure) {
                    remoteErrorMsg = directResult.exceptionOrNull()?.message
                }

                val listResult = supabase.fetchRemotePromos()
                val remoteList = listResult.getOrNull()
                if (remoteList != null) {
                    effectivePromos = remoteList
                    repository.savePromoCodes(effectivePromos)
                } else if (remoteErrorMsg == null) {
                    remoteErrorMsg = listResult.exceptionOrNull()?.message
                }
            }

            val matched = directRemoteMatch
                ?: effectivePromos.firstOrNull { it.code.equals(code, ignoreCase = true) }

            if (matched == null) {
                val msg = if (remoteErrorMsg != null) {
                    "Ошибка Supabase ($remoteErrorMsg)"
                } else {
                    "Промокод не найден или срок действия истёк"
                }
                promoFeedbackFlow.value = PromoFeedback(msg, isError = true)
                return@launch
            }

            val redeemKey = "${config.currentPlayerId}:${matched.code.uppercase()}"
            if (redeemKey in config.redeemedByPlayer) {
                promoFeedbackFlow.value = PromoFeedback("Вы уже активировали этот промокод", isError = true)
                return@launch
            }

            if (matched.currentUses >= matched.maxUses) {
                promoFeedbackFlow.value = PromoFeedback("Лимит активаций этого промокода исчерпан", isError = true)
                return@launch
            }

            val updatedPromo = matched.copy(currentUses = matched.currentUses + 1)
            val updatedList = effectivePromos.filterNot {
                it.code.equals(matched.code, ignoreCase = true)
            } + updatedPromo
            repository.savePromoCodes(updatedList)
            repository.markPromoRedeemed(config.currentPlayerId, matched.code)

            if (supabase.isConfigured()) {
                val patched = supabase.updatePromoUses(matched.code, updatedPromo.currentUses)
                if (!patched) {
                    supabase.upsertPromoCode(updatedPromo)
                }
            }

            when (matched.rewardType) {
                PromoRewardType.GOLD -> {
                    val newLocalBalance = repository.addGoldToPlayer(config.currentPlayerId, matched.goldAmount)
                    val remoteUpdated = if (supabase.isConfigured()) {
                        supabase.giveGoldById(config.currentPlayerId, matched.goldAmount).getOrNull()
                    } else {
                        null
                    }
                    if (remoteUpdated != null) {
                        repository.setPlayerBalance(config.currentPlayerId, remoteUpdated)
                    }
                    val shownBalance = remoteUpdated ?: newLocalBalance
                    promoFeedbackFlow.value = PromoFeedback(
                        "Промокод ${matched.code} активирован: +${formatGoldNumber(matched.goldAmount)} G (Баланс: ${formatGoldNumber(shownBalance)} G)"
                    )
                }

                PromoRewardType.DISCOUNT -> {
                    promoFeedbackFlow.value = PromoFeedback(
                        "Промокод ${matched.code} на скидку -${matched.discountPercent}% активен. Введите его при оформлении в магазине."
                    )
                }
            }
        }
    }

    fun adminGiveGoldById(rawTargetId: String, rawAmount: String) {
        val targetId = rawTargetId.trim()
        val amount = rawAmount.trim().replace(" ", "").toLongOrNull()

        if (targetId.isEmpty()) {
            appendLog("Ошибка: укажите ID игрока", isError = true)
            return
        }
        if (amount == null || amount == 0L) {
            appendLog("Ошибка: введите корректное количество голды", isError = true)
            return
        }

        viewModelScope.launch {
            val sign = if (amount > 0) "+" else ""
            if (supabase.isConfigured()) {
                val cloudResult = supabase.giveGoldById(targetId, amount)
                val cloudBalance = cloudResult.getOrNull()
                if (cloudBalance != null) {
                    repository.setPlayerBalance(targetId, cloudBalance)
                    appendLog(
                        "Облако: выдано $sign${formatGoldNumber(amount)} G игроку ID $targetId. Новый баланс: ${formatGoldNumber(cloudBalance)} G",
                        isSuccess = true
                    )
                } else {
                    val localBalance = repository.addGoldToPlayer(targetId, amount)
                    val err = cloudResult.exceptionOrNull()?.message ?: "ошибка подключения"
                    appendLog(
                        "Ошибка Supabase ($err). Локально: ${formatGoldNumber(localBalance)} G",
                        isError = true
                    )
                }
            } else {
                val localBalance = repository.addGoldToPlayer(targetId, amount)
                appendLog(
                    "Локально: выдано $sign${formatGoldNumber(amount)} G игроку ID $targetId. Баланс: ${formatGoldNumber(localBalance)} G",
                    isError = true
                )
            }
        }
    }

    fun adminCreatePromo(
        rawCode: String,
        rewardType: PromoRewardType,
        rawValue: String,
        rawMaxUses: String
    ) {
        val code = rawCode.trim()
        if (code.length < 2 || code.contains(";") || code.contains("|")) {
            appendLog("Ошибка: введите промокод от 2 символов (без ; и |)", isError = true)
            return
        }
        if (ADMIN_CONSOLE_PROMOS.any { it.equals(code, ignoreCase = true) }) {
            appendLog("Ошибка: этот код зарезервирован за админ-консолью", isError = true)
            return
        }

        val value = rawValue.trim().replace(" ", "").toLongOrNull()
        val maxUses = rawMaxUses.trim().toIntOrNull()?.coerceIn(1, 100_000) ?: 100

        val promo = when (rewardType) {
            PromoRewardType.GOLD -> {
                if (value == null || value <= 0L) {
                    appendLog("Ошибка: укажите количество голды больше 0", isError = true)
                    return
                }
                PromoCodeItem(
                    code = code,
                    rewardType = PromoRewardType.GOLD,
                    goldAmount = value,
                    discountPercent = 0,
                    maxUses = maxUses,
                    currentUses = 0
                )
            }

            PromoRewardType.DISCOUNT -> {
                if (value == null || value !in 1L..90L) {
                    appendLog("Ошибка: скидка должна быть от 1 до 90%", isError = true)
                    return
                }
                PromoCodeItem(
                    code = code,
                    rewardType = PromoRewardType.DISCOUNT,
                    goldAmount = 0L,
                    discountPercent = value.toInt(),
                    maxUses = maxUses,
                    currentUses = 0
                )
            }
        }

        viewModelScope.launch {
            val updated = uiState.value.config.promoCodes.filterNot {
                it.code.equals(code, ignoreCase = true)
            } + promo
            repository.savePromoCodes(updated)

            val desc = if (promo.rewardType == PromoRewardType.GOLD) {
                "+${formatGoldNumber(promo.goldAmount)} G"
            } else {
                "-${promo.discountPercent}%"
            }

            if (supabase.isConfigured()) {
                val cloudResult = supabase.upsertPromoCode(promo)
                if (cloudResult.isSuccess) {
                    appendLog(
                        "Облако: создан промокод ${promo.code} ($desc, лимит: ${promo.maxUses})",
                        isSuccess = true
                    )
                } else {
                    appendLog(
                        "Ошибка сохранения в Supabase: ${cloudResult.exceptionOrNull()?.message ?: "неизвестная ошибка"}",
                        isError = true
                    )
                }
            } else {
                appendLog(
                    "Создан локально ${promo.code} ($desc, лимит: ${promo.maxUses}). Проверьте Secrets Supabase.",
                    isError = true
                )
            }
        }
    }

    fun adminDeletePromo(code: String) {
        viewModelScope.launch {
            val updated = uiState.value.config.promoCodes.filterNot {
                it.code.equals(code, ignoreCase = true)
            }
            repository.savePromoCodes(updated)
            if (supabase.isConfigured()) {
                supabase.deletePromoCode(code)
            }
            appendLog("Промокод $code удалён")
        }
    }

    fun executeConsoleCommand(rawLine: String) {
        val line = rawLine.trim()
        if (line.isEmpty()) return
        appendLog("> $line")

        val parts = line.split(Regex("\\s+"))
        when (parts[0].lowercase()) {
            "/help", "help" -> {
                appendLog("Команды консоли:")
                appendLog("/givegold <ID> <голда> — выдать голду на баланс по ID")
                appendLog("/createpromo <КОД> <голда> [лимит] — создать промокод на голду")
                appendLog("/creatediscount <КОД> <процент> [лимит] — промокод на скидку")
                appendLog("/balance <ID> — проверить баланс игрока по ID")
                appendLog("/listpromos — список всех промокодов")
                appendLog("/delpromo <КОД> — удалить промокод")
                appendLog("/clear — очистить консоль")
            }

            "/givegold", "givegold" -> {
                if (parts.size < 3) {
                    appendLog("Использование: /givegold <ID> <голда>", isError = true)
                } else {
                    adminGiveGoldById(parts[1], parts[2])
                }
            }

            "/createpromo", "createpromo" -> {
                if (parts.size < 3) {
                    appendLog("Использование: /createpromo <КОД> <голда> [лимит]", isError = true)
                } else {
                    val limit = parts.getOrNull(3) ?: "100"
                    adminCreatePromo(parts[1], PromoRewardType.GOLD, parts[2], limit)
                }
            }

            "/creatediscount", "creatediscount" -> {
                if (parts.size < 3) {
                    appendLog("Использование: /creatediscount <КОД> <процент> [лимит]", isError = true)
                } else {
                    val limit = parts.getOrNull(3) ?: "100"
                    adminCreatePromo(parts[1], PromoRewardType.DISCOUNT, parts[2], limit)
                }
            }

            "/delpromo", "delpromo" -> {
                if (parts.size < 2) {
                    appendLog("Использование: /delpromo <КОД>", isError = true)
                } else {
                    adminDeletePromo(parts[1])
                }
            }

            "/listpromos", "listpromos" -> {
                viewModelScope.launch {
                    val list = if (supabase.isConfigured()) {
                        supabase.fetchRemotePromos().getOrNull() ?: uiState.value.config.promoCodes
                    } else {
                        uiState.value.config.promoCodes
                    }
                    if (list.isEmpty()) {
                        appendLog("Активных промокодов пока нет")
                    } else {
                        list.forEach { p ->
                            val reward = if (p.rewardType == PromoRewardType.GOLD) {
                                "+${formatGoldNumber(p.goldAmount)} G"
                            } else {
                                "-${p.discountPercent}%"
                            }
                            appendLog("${p.code} | $reward | ${p.currentUses}/${p.maxUses}")
                        }
                    }
                }
            }

            "/balance", "balance" -> {
                val id = parts.getOrNull(1) ?: uiState.value.config.currentPlayerId
                viewModelScope.launch {
                    val remote = if (supabase.isConfigured()) supabase.fetchPlayerBalance(id) else null
                    val local = uiState.value.config.players[id] ?: 0L
                    val bal = remote ?: local
                    appendLog("Баланс ID $id: ${formatGoldNumber(bal)} G", isSuccess = true)
                }
            }

            "/clear", "clear" -> {
                adminLogsFlow.value = listOf(AdminLogEntry("Консоль очищена."))
            }

            else -> {
                appendLog("Неизвестная команда: ${parts[0]}. Введите /help", isError = true)
            }
        }
    }

    suspend fun verifyDiscountPromoForOrder(rawCode: String): PromoCodeItem? {
        val clean = rawCode.trim()
        if (clean.length < 2) return null

        var directMatch: PromoCodeItem? = null
        var effectivePromos = uiState.value.config.promoCodes
        if (supabase.isConfigured()) {
            directMatch = supabase.fetchRemotePromoByCode(clean).getOrNull()
            val remotePromos = supabase.fetchRemotePromos().getOrNull()
            if (remotePromos != null) {
                effectivePromos = remotePromos
                repository.savePromoCodes(effectivePromos)
            }
        }

        val matched = directMatch?.takeIf { it.rewardType == PromoRewardType.DISCOUNT }
            ?: effectivePromos.firstOrNull {
                it.code.equals(clean, ignoreCase = true) && it.rewardType == PromoRewardType.DISCOUNT
            }
        return if (matched != null && matched.currentUses < matched.maxUses) matched else null
    }

    fun recordOrderAndProceed(
        item: DonatePackage,
        gameId: String,
        appliedPromo: PromoCodeItem?,
        onComplete: (savedToSupabase: Boolean) -> Unit
    ) {
        viewModelScope.launch {
            submittingOrderFlow.value = true
            val saved = if (supabase.isConfigured()) {
                supabase.submitOrder(
                    item = item,
                    gameId = gameId,
                    appliedPromo = appliedPromo
                ).isSuccess
            } else {
                false
            }
            submittingOrderFlow.value = false
            onComplete(saved)
        }
    }

    private fun appendLog(text: String, isError: Boolean = false, isSuccess: Boolean = false) {
        adminLogsFlow.update { current ->
            (current + AdminLogEntry(text = text, isError = isError, isSuccess = isSuccess)).takeLast(40)
        }
    }

    private data class AdminBundle(
        val isAdminOpen: Boolean,
        val feedback: PromoFeedback?,
        val logs: List<AdminLogEntry>,
        val isSubmitting: Boolean
    )
}
