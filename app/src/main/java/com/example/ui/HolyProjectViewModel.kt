package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminLogEntry
import com.example.data.AppDestination
import com.example.data.BotConfig
import com.example.data.BotConfigRepository
import com.example.data.CurrencyFilter
import com.example.data.DonatePackage
import com.example.data.PaymentMethod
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
    val currencyFilter: CurrencyFilter = CurrencyFilter.ALL,
    val selectedPackage: DonatePackage? = null,
    val config: BotConfig = BotConfig(),
    val isAdminConsoleOpen: Boolean = false,
    val promoFeedback: PromoFeedback? = null,
    val adminLogs: List<AdminLogEntry> = emptyList(),
    val isSubmittingOrder: Boolean = false
)

class HolyProjectViewModel(application: Application) : AndroidViewModel(application) {

    private companion object {
        const val ADMIN_CONSOLE_PROMO = "HolyProjectDHDJE"
    }

    private val repository = BotConfigRepository(application.applicationContext)
    private val supabase = SupabaseRepository()

    private val destinationFlow = MutableStateFlow(AppDestination.STORE)
    private val currencyFilterFlow = MutableStateFlow(CurrencyFilter.ALL)
    private val selectedPackageFlow = MutableStateFlow<DonatePackage?>(null)
    private val adminOpenFlow = MutableStateFlow(false)
    private val promoFeedbackFlow = MutableStateFlow<PromoFeedback?>(null)
    private val submittingOrderFlow = MutableStateFlow(false)
    private val adminLogsFlow = MutableStateFlow(
        listOf(
            AdminLogEntry("Админ-консоль HolyProject готова. Введите /help для списка команд.")
        )
    )

    val uiState: StateFlow<HolyUiState> = combine(
        repository.configFlow,
        combine(destinationFlow, currencyFilterFlow, selectedPackageFlow) { d, c, p -> Triple(d, c, p) },
        combine(adminOpenFlow, promoFeedbackFlow, adminLogsFlow, submittingOrderFlow) { admin, feedback, logs, sub ->
            AdminBundle(admin, feedback, logs, sub)
        }
    ) { config, nav, adminBundle ->
        HolyUiState(
            currentDestination = nav.first,
            currencyFilter = nav.second,
            selectedPackage = nav.third,
            config = config,
            isAdminConsoleOpen = adminBundle.isAdminOpen,
            promoFeedback = adminBundle.feedback,
            adminLogs = adminBundle.logs,
            isSubmittingOrder = adminBundle.isSubmitting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HolyUiState()
    )

    init {
        viewModelScope.launch {
            val playerId = repository.ensurePlayerIdInitialized()
            syncFromSupabase(playerId)
        }
    }

    private suspend fun syncFromSupabase(playerId: String) {
        if (!supabase.isConfigured()) return
        supabase.registerPlayerIfMissing(playerId)
        val remoteBalance = supabase.fetchPlayerBalance(playerId)
        if (remoteBalance != null) {
            repository.setPlayerBalance(playerId, remoteBalance)
        }
        val remotePromos = supabase.fetchRemotePromos()
        if (remotePromos.isNotEmpty()) {
            val localPromos = uiState.value.config.promoCodes
            val merged = LinkedHashMap<String, PromoCodeItem>()
            localPromos.forEach { merged[it.code.uppercase()] = it }
            remotePromos.forEach { merged[it.code.uppercase()] = it }
            repository.savePromoCodes(merged.values.toList())
        }
    }

    fun refreshPlayerBalance() {
        val playerId = uiState.value.config.currentPlayerId
        viewModelScope.launch {
            syncFromSupabase(playerId)
        }
    }

    fun selectDestination(destination: AppDestination) {
        destinationFlow.value = destination
    }

    fun selectCurrencyFilter(filter: CurrencyFilter) {
        currencyFilterFlow.value = filter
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

        if (code.equals(ADMIN_CONSOLE_PROMO, ignoreCase = true)) {
            adminOpenFlow.value = true
            promoFeedbackFlow.value = PromoFeedback("Доступ открыт: Админ-консоль HolyProject")
            appendLog("Админ-консоль активирована. Текущий ID: ${uiState.value.config.currentPlayerId}", isSuccess = true)
            return
        }

        viewModelScope.launch {
            val config = uiState.value.config
            // Refresh remote promos if Supabase is available
            if (supabase.isConfigured()) {
                val remotePromos = supabase.fetchRemotePromos()
                if (remotePromos.isNotEmpty()) {
                    val merged = LinkedHashMap<String, PromoCodeItem>()
                    config.promoCodes.forEach { merged[it.code.uppercase()] = it }
                    remotePromos.forEach { merged[it.code.uppercase()] = it }
                    repository.savePromoCodes(merged.values.toList())
                }
            }

            val latestConfig = uiState.value.config
            val matched = latestConfig.promoCodes.firstOrNull {
                it.code.equals(code, ignoreCase = true)
            }

            if (matched == null) {
                promoFeedbackFlow.value = PromoFeedback("Промокод не найден или срок действия истёк", isError = true)
                return@launch
            }

            val redeemKey = "${latestConfig.currentPlayerId}:${matched.code.uppercase()}"
            if (redeemKey in latestConfig.redeemedByPlayer) {
                promoFeedbackFlow.value = PromoFeedback("Вы уже активировали этот промокод", isError = true)
                return@launch
            }

            if (matched.currentUses >= matched.maxUses) {
                promoFeedbackFlow.value = PromoFeedback("Лимит активаций этого промокода исчерпан", isError = true)
                return@launch
            }

            val updatedPromo = matched.copy(currentUses = matched.currentUses + 1)
            val updatedList = latestConfig.promoCodes.map {
                if (it.code.equals(matched.code, ignoreCase = true)) updatedPromo else it
            }
            repository.savePromoCodes(updatedList)
            repository.markPromoRedeemed(latestConfig.currentPlayerId, matched.code)
            if (supabase.isConfigured()) {
                supabase.upsertPromoCode(updatedPromo)
            }

            when (matched.rewardType) {
                PromoRewardType.GOLD -> {
                    val newLocalBalance = repository.addGoldToPlayer(latestConfig.currentPlayerId, matched.goldAmount)
                    val remoteUpdated = if (supabase.isConfigured()) {
                        supabase.giveGoldById(latestConfig.currentPlayerId, matched.goldAmount)
                    } else {
                        null
                    }
                    if (remoteUpdated != null) {
                        repository.setPlayerBalance(latestConfig.currentPlayerId, remoteUpdated)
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
            val localBalance = repository.addGoldToPlayer(targetId, amount)
            val remoteBalance = if (supabase.isConfigured()) {
                supabase.giveGoldById(targetId, amount)
            } else {
                null
            }
            if (remoteBalance != null) {
                repository.setPlayerBalance(targetId, remoteBalance)
            }
            val finalBalance = remoteBalance ?: localBalance
            val sign = if (amount > 0) "+" else ""
            appendLog(
                "Выдано $sign${formatGoldNumber(amount)} G игроку ID $targetId. Новый баланс: ${formatGoldNumber(finalBalance)} G",
                isSuccess = true
            )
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
        if (code.equals(ADMIN_CONSOLE_PROMO, ignoreCase = true)) {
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
            if (supabase.isConfigured()) {
                supabase.upsertPromoCode(promo)
            }
            val desc = if (promo.rewardType == PromoRewardType.GOLD) {
                "+${formatGoldNumber(promo.goldAmount)} G"
            } else {
                "-${promo.discountPercent}%"
            }
            appendLog(
                "Создан промокод ${promo.code} ($desc, лимит: ${promo.maxUses})",
                isSuccess = true
            )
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
                val list = uiState.value.config.promoCodes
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

        val matched = uiState.value.config.promoCodes.firstOrNull {
            it.code.equals(clean, ignoreCase = true) && it.rewardType == PromoRewardType.DISCOUNT
        }
        return if (matched != null && matched.currentUses < matched.maxUses) matched else null
    }

    fun recordOrderAndProceed(
        item: DonatePackage,
        paymentMethod: PaymentMethod,
        gameId: String,
        appliedPromo: PromoCodeItem?,
        onComplete: (savedToSupabase: Boolean) -> Unit
    ) {
        viewModelScope.launch {
            submittingOrderFlow.value = true
            val saved = if (supabase.isConfigured()) {
                supabase.submitOrder(
                    item = item,
                    paymentMethod = paymentMethod,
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
