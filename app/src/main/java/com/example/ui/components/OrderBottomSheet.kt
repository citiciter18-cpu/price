package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BotConfig
import com.example.data.CurrencyFilter
import com.example.data.DonatePackage
import com.example.data.PaymentMethod
import com.example.data.PromoCodeItem
import com.example.data.buildOrderMessage
import com.example.data.calculateDiscountedPrice
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MoltenGoldBright
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TacticalCyan
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderBottomSheet(
    donatePackage: DonatePackage,
    config: BotConfig,
    initialFilter: CurrencyFilter,
    isSubmittingOrder: Boolean,
    onDismiss: () -> Unit,
    onValidatePromo: suspend (String) -> PromoCodeItem?,
    onSendToTelegram: (
        paymentMethod: PaymentMethod,
        gameId: String,
        appliedPromo: PromoCodeItem?,
        orderText: String
    ) -> Unit,
    onCopyOrderText: (orderText: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var paymentMethod by remember(donatePackage.id, initialFilter) {
        mutableStateOf(
            if (initialFilter == CurrencyFilter.STARS) PaymentMethod.STARS else PaymentMethod.RUB
        )
    }
    var gameId by remember(donatePackage.id, config.currentPlayerId) {
        mutableStateOf(config.currentPlayerId)
    }
    var promoInput by remember(donatePackage.id) { mutableStateOf("") }
    var appliedPromo by remember(donatePackage.id) { mutableStateOf<PromoCodeItem?>(null) }
    var promoStatusText by remember(donatePackage.id) { mutableStateOf<String?>(null) }
    var promoStatusError by remember(donatePackage.id) { mutableStateOf(false) }
    var checkingPromo by remember(donatePackage.id) { mutableStateOf(false) }

    val discount = appliedPromo?.discountPercent ?: 0
    val finalRub = calculateDiscountedPrice(donatePackage.priceRub, discount)
    val finalStars = calculateDiscountedPrice(donatePackage.priceStars, discount)

    val formattedOrderText = remember(config, donatePackage, paymentMethod, gameId, appliedPromo) {
        buildOrderMessage(
            config = config,
            item = donatePackage,
            paymentMethod = paymentMethod,
            gameId = gameId,
            appliedPromo = appliedPromo
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.sheet_order_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MoltenGoldBright
                )
                Text(
                    text = donatePackage.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.sheet_payment_method),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentOptionChip(
                        label = stringResource(R.string.sheet_payment_rub),
                        selected = paymentMethod == PaymentMethod.RUB,
                        accentColor = MoltenGold,
                        onClick = { paymentMethod = PaymentMethod.RUB },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("order_pay_rub")
                    )
                    PaymentOptionChip(
                        label = stringResource(R.string.sheet_payment_stars),
                        selected = paymentMethod == PaymentMethod.STARS,
                        accentColor = TacticalCyan,
                        onClick = { paymentMethod = PaymentMethod.STARS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("order_pay_stars")
                    )
                }
            }

            OutlinedTextField(
                value = gameId,
                onValueChange = { gameId = it },
                label = { Text(stringResource(R.string.sheet_game_id_label)) },
                placeholder = { Text(stringResource(R.string.sheet_game_id_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MoltenGold,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedContainerColor = ObsidianVoid,
                    unfocusedContainerColor = ObsidianVoid
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_game_id_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = promoInput,
                        onValueChange = { promoInput = it.uppercase() },
                        label = { Text(stringResource(R.string.sheet_promo_label)) },
                        placeholder = { Text(stringResource(R.string.sheet_promo_placeholder)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MoltenGold,
                            unfocusedBorderColor = ObsidianOutline,
                            focusedContainerColor = ObsidianVoid,
                            unfocusedContainerColor = ObsidianVoid
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("order_promo_input")
                    )

                    OutlinedButton(
                        enabled = !checkingPromo,
                        onClick = {
                            val clean = promoInput.trim().uppercase()
                            if (clean.isEmpty()) {
                                appliedPromo = null
                                promoStatusText = null
                                promoStatusError = false
                            } else {
                                scope.launch {
                                    checkingPromo = true
                                    val matched = onValidatePromo(clean)
                                    checkingPromo = false
                                    if (matched != null) {
                                        appliedPromo = matched
                                        promoStatusText = "Промокод ${matched.code} активен: скидка ${matched.discountPercent}%"
                                        promoStatusError = false
                                    } else {
                                        appliedPromo = null
                                        promoStatusText = "Промокод не найден или неактивен"
                                        promoStatusError = true
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("apply_promo_button")
                    ) {
                        if (checkingPromo) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MoltenGold,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text(text = stringResource(R.string.sheet_promo_apply))
                        }
                    }
                }

                if (promoStatusText != null) {
                    Text(
                        text = promoStatusText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (promoStatusError) CrimsonAlert else SuccessEmerald
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.sheet_total_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (paymentMethod == PaymentMethod.RUB) "$finalRub руб" else "$finalStars звезд",
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (paymentMethod == PaymentMethod.RUB) MoltenGoldBright else TacticalCyan
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Продавец",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = config.formattedHandle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.sheet_contact_notice, config.formattedHandle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                enabled = !isSubmittingOrder,
                onClick = {
                    onSendToTelegram(paymentMethod, gameId, appliedPromo, formattedOrderText)
                },
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoltenGold,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("order_send_telegram_button")
            ) {
                if (isSubmittingOrder) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Сохраняем заявку...",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.sheet_cta_telegram, config.formattedHandle),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedButton(
                onClick = { onCopyOrderText(formattedOrderText) },
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("order_copy_text_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.sheet_cta_copy_order))
            }
        }
    }
}

@Composable
private fun PaymentOptionChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ObsidianElevated else ObsidianVoid)
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                color = if (selected) accentColor else ObsidianOutline,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
