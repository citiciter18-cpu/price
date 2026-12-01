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
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.ConfirmationNumber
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
import com.example.ui.screens.DonateStoreScreen
import com.example.ui.screens.PromoAndAdminScreen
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
                destination = AppDestination.PROMO,
                labelRes = R.string.nav_promo,
                selectedIcon = Icons.Filled.ConfirmationNumber,
                unselectedIcon = Icons.Outlined.ConfirmationNumber,
                testTag = "nav_promo"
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

    BackHandler(enabled = uiState.currentDestination != AppDestination.STORE) {
        viewModel.selectDestination(AppDestination.STORE)
    }

    val contactCopiedMsg = stringResource(R.string.contact_copied)
    val orderCopiedMsg = stringResource(R.string.order_copied_toast)
    val idCopiedMsg = stringResource(R.string.id_copied)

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
                                },
                                onCopyPlayerId = { id ->
                                    copyToClipboard(
                                        label = "player_id",
                                        text = id,
                                        feedback = "$idCopiedMsg: $id"
                                    )
                                }
                            )
                        }

                        AppDestination.PROMO -> {
                            PromoAndAdminScreen(
                                config = uiState.config,
                                isAdminConsoleOpen = uiState.isAdminConsoleOpen,
                                promoFeedback = uiState.promoFeedback,
                                adminLogs = uiState.adminLogs,
                                onCopyPlayerId = { id ->
                                    copyToClipboard(
                                        label = "player_id",
                                        text = id,
                                        feedback = "$idCopiedMsg: $id"
                                    )
                                },
                                onRefreshBalance = {
                                    viewModel.refreshPlayerBalance()
                                    showFeedback("Баланс обновлён")
                                },
                                onActivatePromo = viewModel::activatePromoCode,
                                onCloseAdminConsole = viewModel::closeAdminConsole,
                                onAdminGiveGold = viewModel::adminGiveGoldById,
                                onAdminCreatePromo = viewModel::adminCreatePromo,
                                onAdminDeletePromo = viewModel::adminDeletePromo,
                                onRunConsoleCommand = viewModel::executeConsoleCommand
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
                onValidatePromo = { code -> viewModel.verifyDiscountPromoForOrder(code) },
                onSendToTelegram = { paymentMethod, gameId, appliedPromo, orderText ->
                    viewModel.recordOrderAndProceed(
                        item = activePackage,
                        paymentMethod = paymentMethod,
                        gameId = gameId,
                        appliedPromo = appliedPromo
                    ) {
                        copyToClipboard(
                            label = "order_text",
                            text = orderText,
                            feedback = orderCopiedMsg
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
