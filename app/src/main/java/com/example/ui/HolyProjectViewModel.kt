package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDestination
import com.example.data.BotConfig
import com.example.data.BotConfigRepository
import com.example.data.CodeTab
import com.example.data.CurrencyFilter
import com.example.data.DonatePackage
import com.example.data.HtmlTemplateGenerator
import com.example.data.PaymentMethod
import com.example.data.PromoCodeItem
import com.example.data.SupabaseRepository
import com.example.data.SupabaseStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HolyUiState(
    val currentDestination: AppDestination = AppDestination.STORE,
    val currencyFilter: CurrencyFilter = CurrencyFilter.ALL,
    val selectedPackage: DonatePackage? = null,
    val selectedCodeTab: CodeTab = CodeTab.HTML,
    val config: BotConfig = BotConfig(),
    val supabaseStatus: SupabaseStatus = SupabaseStatus.NotConfigured,
    val supabaseHost: String = "",
    val isSubmittingOrder: Boolean = false,
    val generatedHtml: String = HtmlTemplateGenerator.generateHtml(BotConfig()),
    val generatedSql: String = HtmlTemplateGenerator.generateSupabaseSql(BotConfig()),
    val setupGuide: String = HtmlTemplateGenerator.generateSetupGuide(BotConfig())
)

class HolyProjectViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BotConfigRepository(application.applicationContext)
    private val supabase = SupabaseRepository()

    private val navigationState = MutableStateFlow(
        Triple(AppDestination.STORE, CurrencyFilter.ALL, CodeTab.HTML)
    )
    private val selectedPackageFlow = MutableStateFlow<DonatePackage?>(null)
    private val supabaseStatusFlow = MutableStateFlow<SupabaseStatus>(
        if (supabase.isConfigured()) SupabaseStatus.Checking else SupabaseStatus.NotConfigured
    )
    private val remotePromosFlow = MutableStateFlow<List<PromoCodeItem>>(emptyList())
    private val submittingOrderFlow = MutableStateFlow(false)

    val uiState: StateFlow<HolyUiState> = combine(
        repository.configFlow,
        navigationState,
        selectedPackageFlow,
        combine(supabaseStatusFlow, remotePromosFlow, submittingOrderFlow) { status, remotePromos, submitting ->
            Triple(status, remotePromos, submitting)
        }
    ) { localConfig, nav, selectedPkg, syncBundle ->
        val (status, remotePromos, submitting) = syncBundle
        val mergedPromos = mergePromoCodes(localConfig.promoCodes, remotePromos)
        val effectiveConfig = localConfig.copy(promoCodes = mergedPromos)

        HolyUiState(
            currentDestination = nav.first,
            currencyFilter = nav.second,
            selectedPackage = selectedPkg,
            selectedCodeTab = nav.third,
            config = effectiveConfig,
            supabaseStatus = status,
            supabaseHost = supabase.maskedHost(),
            isSubmittingOrder = submitting,
            generatedHtml = HtmlTemplateGenerator.generateHtml(
                config = effectiveConfig,
                supabaseUrl = supabase.rawUrl,
                supabaseAnonKey = supabase.rawAnonKey
            ),
            generatedSql = HtmlTemplateGenerator.generateSupabaseSql(effectiveConfig),
            setupGuide = HtmlTemplateGenerator.generateSetupGuide(effectiveConfig)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HolyUiState(
            supabaseStatus = if (supabase.isConfigured()) SupabaseStatus.Checking else SupabaseStatus.NotConfigured,
            supabaseHost = supabase.maskedHost()
        )
    )

    init {
        syncSupabase()
    }

    fun syncSupabase() {
        if (!supabase.isConfigured()) {
            supabaseStatusFlow.value = SupabaseStatus.NotConfigured
            return
        }
        viewModelScope.launch {
            supabaseStatusFlow.value = SupabaseStatus.Checking
            val result = supabase.testAndFetchPromos()
            supabaseStatusFlow.value = result.status
            if (result.remotePromos.isNotEmpty()) {
                remotePromosFlow.value = result.remotePromos
            }
        }
    }

    fun selectDestination(destination: AppDestination) {
        navigationState.update { it.copy(first = destination) }
    }

    fun selectCurrencyFilter(filter: CurrencyFilter) {
        navigationState.update { it.copy(second = filter) }
    }

    fun selectCodeTab(tab: CodeTab) {
        navigationState.update { it.copy(third = tab) }
    }

    fun openOrderSheet(donatePackage: DonatePackage) {
        selectedPackageFlow.value = donatePackage
    }

    fun dismissOrderSheet() {
        selectedPackageFlow.value = null
    }

    fun saveBotSettings(
        serverName: String,
        sellerUsername: String
    ) {
        viewModelScope.launch {
            repository.saveSettings(
                serverName = serverName,
                sellerUsername = sellerUsername
            )
        }
    }

    fun addPromoCode(rawCode: String, rawDiscount: String): Boolean {
        val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        val discount = rawDiscount.trim().toIntOrNull()
        if (code.length < 2 || discount == null || discount !in 1..90) {
            return false
        }
        val currentList = uiState.value.config.promoCodes
        val updated = currentList.filterNot { it.code.equals(code, ignoreCase = true) } +
            PromoCodeItem(code = code, discountPercent = discount)
        viewModelScope.launch {
            repository.savePromoCodes(updated)
        }
        return true
    }

    fun removePromoCode(code: String) {
        val updated = uiState.value.config.promoCodes.filterNot {
            it.code.equals(code, ignoreCase = true)
        }
        remotePromosFlow.update { list -> list.filterNot { it.code.equals(code, ignoreCase = true) } }
        viewModelScope.launch {
            repository.savePromoCodes(updated)
        }
    }

    suspend fun verifyPromoCode(rawCode: String): PromoCodeItem? {
        val clean = rawCode.trim().uppercase()
        if (clean.length < 2) return null

        if (supabase.isConfigured()) {
            val remoteMatch = supabase.validatePromoCode(clean)
            if (remoteMatch != null) return remoteMatch
        }

        return uiState.value.config.promoCodes.firstOrNull {
            it.code.equals(clean, ignoreCase = true)
        }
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

    private fun mergePromoCodes(
        local: List<PromoCodeItem>,
        remote: List<PromoCodeItem>
    ): List<PromoCodeItem> {
        if (remote.isEmpty()) return local
        val map = LinkedHashMap<String, PromoCodeItem>()
        remote.forEach { map[it.code.uppercase()] = it }
        local.forEach { map.putIfAbsent(it.code.uppercase(), it) }
        return map.values.toList()
    }
}
