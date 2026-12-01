package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDestination
import com.example.ui.HolyProjectViewModel
import com.example.ui.components.OrderBottomSheet
import com.example.ui.screens.CodeStudioScreen
import com.example.ui.screens.DonateStoreScreen
import com.example.ui.screens.HtmlPreviewScreen
import com.example.ui.theme.HolyProjectTheme
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MoltenGoldContainer
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SteelMutedText
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            HolyProjectTheme {
                HolyProjectApp()
            }
        }
    }
}

private data class NavItemSpec(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun HolyProjectApp(
    viewModel: HolyProjectViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val navItems = remember {
        listOf(
            NavItemSpec(
                destination = AppDestination.STORE,
                labelRes = R.string.nav_store,
                selectedIcon = Icons.Filled.Storefront,
                unselectedIcon = Icons.Outlined.Storefront,
                testTag = "nav_store"
            ),
            NavItemSpec(
                destination = AppDestination.HTML_PREVIEW,
                labelRes = R.string.nav_preview,
                selectedIcon = Icons.Filled.Language,
                unselectedIcon = Icons.Outlined.Language,
                testTag = "nav_preview"
            ),
            NavItemSpec(
                destination = AppDestination.CODE_STUDIO,
                labelRes = R.string.nav_code,
                selectedIcon = Icons.Filled.Code,
                unselectedIcon = Icons.Outlined.Code,
                testTag = "nav_code"
            )
        )
    }

    fun showFeedback(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun copyToClipboard(label: String, text: String, feedback: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        showFeedback(feedback)
    }

    fun openTelegram(handle: String, prefillText: String? = null) {
        val clean = handle.trim().removePrefix("@").ifBlank { "westlucky" }
        val url = if (prefillText.isNullOrBlank()) {
            "https://t.me/$clean"
        } else {
            "https://t.me/$clean?text=${Uri.encode(prefillText)}"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            showFeedback("Откройте Telegram и напишите @$clean")
        }
    }

    fun sharePlainText(subject: String, text: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, subject))
        }
    }

    BackHandler(enabled = uiState.currentDestination != AppDestination.STORE) {
        viewModel.selectDestination(AppDestination.STORE)
    }

    val contactCopiedMsg = stringResource(R.string.contact_copied)
    val orderCopiedMsg = stringResource(R.string.order_copied_toast)
    val codeCopiedMsg = stringResource(R.string.code_copied_message)
    val settingsSavedMsg = stringResource(R.string.code_settings_saved)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.currentDestination == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectDestination(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MoltenGold,
                                    selectedTextColor = MoltenGold,
                                    indicatorColor = MoltenGoldContainer,
                                    unselectedIconColor = SteelMutedText,
                                    unselectedTextColor = SteelMutedText
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.currentDestination == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectDestination(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MoltenGold,
                                    selectedTextColor = MoltenGold,
                                    indicatorColor = MoltenGoldContainer,
                                    unselectedIconColor = SteelMutedText,
                                    unselectedTextColor = SteelMutedText
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                    Spacer(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(ObsidianOutline)
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (uiState.currentDestination) {
                        AppDestination.STORE -> {
                            DonateStoreScreen(
                                config = uiState.config,
                                supabaseStatus = uiState.supabaseStatus,
                                currencyFilter = uiState.currencyFilter,
                                onFilterChange = viewModel::selectCurrencyFilter,
                                onPackageClick = viewModel::openOrderSheet,
                                onOpenSellerTelegram = {
                                    openTelegram(uiState.config.cleanHandle)
                                },
                                onCopySellerHandle = {
                                    copyToClipboard(
                                        label = "seller_handle",
                                        text = uiState.config.formattedHandle,
                                        feedback = "$contactCopiedMsg: ${uiState.config.formattedHandle}"
                                    )
                                }
                            )
                        }

                        AppDestination.HTML_PREVIEW -> {
                            HtmlPreviewScreen(
                                htmlContent = uiState.generatedHtml,
                                onCopyHtml = {
                                    copyToClipboard(
                                        label = "index.html",
                                        text = uiState.generatedHtml,
                                        feedback = "HTML скопирован в буфер обмена"
                                    )
                                },
                                onShareHtml = {
                                    sharePlainText(
                                        subject = "${uiState.config.serverName} — index.html",
                                        text = uiState.generatedHtml
                                    )
                                }
                            )
                        }

                        AppDestination.CODE_STUDIO -> {
                            CodeStudioScreen(
                                config = uiState.config,
                                supabaseStatus = uiState.supabaseStatus,
                                supabaseHost = uiState.supabaseHost,
                                selectedTab = uiState.selectedCodeTab,
                                generatedHtml = uiState.generatedHtml,
                                generatedSql = uiState.generatedSql,
                                setupGuide = uiState.setupGuide,
                                onSelectTab = viewModel::selectCodeTab,
                                onSyncSupabase = {
                                    viewModel.syncSupabase()
                                    showFeedback("Синхронизация с Supabase...")
                                },
                                onSaveSettings = { server, seller ->
                                    viewModel.saveBotSettings(server, seller)
                                    showFeedback(settingsSavedMsg)
                                },
                                onAddPromo = { code, discount ->
                                    val added = viewModel.addPromoCode(code, discount)
                                    if (added) {
                                        showFeedback("Промокод ${code.trim().uppercase()} добавлен")
                                    } else {
                                        showFeedback("Введите код от 2 символов и скидку 1-90%")
                                    }
                                    added
                                },
                                onRemovePromo = { code ->
                                    viewModel.removePromoCode(code)
                                    showFeedback("Промокод $code удалён")
                                },
                                onCopyCode = { label, text ->
                                    copyToClipboard(
                                        label = label,
                                        text = text,
                                        feedback = "$label: $codeCopiedMsg"
                                    )
                                },
                                onShareCode = { label, text ->
                                    sharePlainText(
                                        subject = "${uiState.config.serverName} — $label",
                                        text = text
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        val activePackage = uiState.selectedPackage
        if (activePackage != null) {
            OrderBottomSheet(
                donatePackage = activePackage,
                config = uiState.config,
                initialFilter = uiState.currencyFilter,
                isSubmittingOrder = uiState.isSubmittingOrder,
                onDismiss = viewModel::dismissOrderSheet,
                onValidatePromo = { code -> viewModel.verifyPromoCode(code) },
                onSendToTelegram = { paymentMethod, gameId, appliedPromo, orderText ->
                    viewModel.recordOrderAndProceed(
                        item = activePackage,
                        paymentMethod = paymentMethod,
                        gameId = gameId,
                        appliedPromo = appliedPromo
                    ) { savedToSupabase ->
                        val msg = if (savedToSupabase) {
                            "Заявка сохранена в Supabase и скопирована"
                        } else {
                            orderCopiedMsg
                        }
                        copyToClipboard(
                            label = "order_text",
                            text = orderText,
                            feedback = msg
                        )
                        openTelegram(uiState.config.cleanHandle, orderText)
                        viewModel.dismissOrderSheet()
                    }
                },
                onCopyOrderText = { orderText ->
                    copyToClipboard(
                        label = "order_text",
                        text = orderText,
                        feedback = orderCopiedMsg
                    )
                }
            )
        }
    }
}
