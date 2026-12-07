package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AdminLogEntry
import com.example.data.BotConfig
import com.example.data.PromoCodeItem
import com.example.data.PromoRewardType
import com.example.data.formatGoldNumber
import com.example.ui.PromoFeedback
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MoltenGoldBright
import com.example.ui.theme.MoltenGoldContainer
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalCyanContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PromoAndAdminScreen(
    config: BotConfig,
    isCloudConnected: Boolean,
    isAdminConsoleOpen: Boolean,
    promoFeedback: PromoFeedback?,
    adminLogs: List<AdminLogEntry>,
    onCopyPlayerId: (String) -> Unit,
    onRefreshBalance: () -> Unit,
    onWithdrawGold: () -> Unit,
    onSelectTheme: (com.example.data.AppColorTheme) -> Unit,
    onActivatePromo: (String) -> Unit,
    onCloseAdminConsole: () -> Unit,
    onAdminGiveGold: (targetId: String, amount: String) -> Unit,
    onAdminCreatePromo: (code: String, rewardType: PromoRewardType, value: String, maxUses: String) -> Unit,
    onAdminDeletePromo: (String) -> Unit,
    onRunConsoleCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var promoInput by remember { mutableStateOf("") }
    var targetPlayerId by remember { mutableStateOf(config.currentPlayerId) }
    var goldAmountInput by remember { mutableStateOf("5000") }

    var newPromoCode by remember { mutableStateOf("") }
    var newPromoType by remember { mutableStateOf(PromoRewardType.GOLD) }
    var newPromoValue by remember { mutableStateOf("5000") }
    var newPromoMaxUses by remember { mutableStateOf("100") }

    var consoleCommand by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "player_profile_card") {
                PlayerIdBalanceCard(
                    config = config,
                    onCopyId = { onCopyPlayerId(config.currentPlayerId) },
                    onRefresh = onRefreshBalance,
                    onWithdrawGold = onWithdrawGold
                )
            }

            item(key = "theme_picker_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Цветовая тема",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        com.example.ui.components.ThemeColorPickerRow(
                            selectedTheme = config.selectedTheme,
                            onSelectTheme = onSelectTheme
                        )
                    }
                }
            }

            item(key = "promo_activation_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ConfirmationNumber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.promo_screen_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.promo_screen_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedTextField(
                            value = promoInput,
                            onValueChange = { promoInput = it },
                            label = { Text(stringResource(R.string.promo_input_label)) },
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
                                .testTag("promo_code_activate_input")
                        )

                        Button(
                            onClick = {
                                onActivatePromo(promoInput)
                                promoInput = ""
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MoltenGold,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("promo_code_activate_button")
                        ) {
                            Text(
                                text = stringResource(R.string.promo_activate_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (promoFeedback != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ObsidianVoid,
                                border = BorderStroke(
                                    1.dp,
                                    if (promoFeedback.isError) CrimsonAlert.copy(alpha = 0.55f)
                                    else SuccessEmerald.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = promoFeedback.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (promoFeedback.isError) CrimsonAlert else SuccessEmerald,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "admin_console_section") {
                AnimatedVisibility(visible = isAdminConsoleOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Admin Header Banner
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianCard,
                            border = BorderStroke(
                                1.3.dp,
                                Brush.linearGradient(
                                    colors = listOf(TacticalCyan, MoltenGold)
                                )
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(TacticalCyanContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = TacticalCyan
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = stringResource(R.string.admin_console_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TacticalCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isCloudConnected) {
                                                "Облако Supabase подключено — работает на всех аккаунтах"
                                            } else {
                                                "Локальный режим — проверьте Secrets Supabase"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isCloudConnected) SuccessEmerald else CrimsonAlert
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = onCloseAdminConsole,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("close_admin_console_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.admin_console_close),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // 1. Give Gold by ID Panel
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.admin_give_gold_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MoltenGoldBright
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdminTextField(
                                        value = targetPlayerId,
                                        onValueChange = { targetPlayerId = it },
                                        label = stringResource(R.string.admin_target_id_label),
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_target_id_input")
                                    )
                                    AdminTextField(
                                        value = goldAmountInput,
                                        onValueChange = { goldAmountInput = it.filter { ch -> ch.isDigit() || ch == '-' } },
                                        label = stringResource(R.string.admin_gold_amount_label),
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_gold_amount_input")
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("5000", "10000", "20000", "100000").forEach { preset ->
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = ObsidianElevated,
                                            border = BorderStroke(1.dp, ObsidianOutline),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(9.dp))
                                                .clickable { goldAmountInput = preset }
                                        ) {
                                            Text(
                                                text = "+${formatGoldNumber(preset.toLong())} G",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MoltenGoldBright,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }

                                if (config.players.isNotEmpty()) {
                                    Text(
                                        text = "Зарегистрированные ID:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        config.players.entries.forEach { (pid, bal) ->
                                            Surface(
                                                shape = RoundedCornerShape(9.dp),
                                                color = ObsidianVoid,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (targetPlayerId == pid) TacticalCyan else ObsidianOutline
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .clickable { targetPlayerId = pid }
                                            ) {
                                                Text(
                                                    text = "ID $pid (${formatGoldNumber(bal)} G)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onAdminGiveGold(targetPlayerId, goldAmountInput) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MoltenGold,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_give_gold_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.admin_give_gold_btn),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // 2. Create Any Promo Code Panel
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.admin_create_promo_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TacticalCyan
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RewardTypeChip(
                                        label = stringResource(R.string.admin_reward_gold),
                                        selected = newPromoType == PromoRewardType.GOLD,
                                        accent = MoltenGold,
                                        onClick = {
                                            newPromoType = PromoRewardType.GOLD
                                            newPromoValue = "5000"
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_promo_type_gold")
                                    )
                                    RewardTypeChip(
                                        label = stringResource(R.string.admin_reward_discount),
                                        selected = newPromoType == PromoRewardType.DISCOUNT,
                                        accent = TacticalCyan,
                                        onClick = {
                                            newPromoType = PromoRewardType.DISCOUNT
                                            newPromoValue = "15"
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_promo_type_discount")
                                    )
                                }

                                AdminTextField(
                                    value = newPromoCode,
                                    onValueChange = { newPromoCode = it },
                                    label = stringResource(R.string.admin_new_promo_code_label),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_new_promo_code_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AdminTextField(
                                        value = newPromoValue,
                                        onValueChange = { newPromoValue = it.filter(Char::isDigit) },
                                        label = if (newPromoType == PromoRewardType.GOLD) "Голда (G)" else "Скидка (%)",
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_new_promo_value_input")
                                    )
                                    AdminTextField(
                                        value = newPromoMaxUses,
                                        onValueChange = { newPromoMaxUses = it.filter(Char::isDigit) },
                                        label = stringResource(R.string.admin_max_uses_label),
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_new_promo_limit_input")
                                    )
                                }

                                Button(
                                    onClick = {
                                        onAdminCreatePromo(
                                            newPromoCode,
                                            newPromoType,
                                            newPromoValue,
                                            newPromoMaxUses
                                        )
                                        newPromoCode = ""
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TacticalCyan,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_create_promo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.admin_create_promo_btn),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (config.promoCodes.isNotEmpty()) {
                                    Text(
                                        text = stringResource(R.string.admin_active_promos_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        config.promoCodes.forEach { promo ->
                                            ActivePromoRow(
                                                promo = promo,
                                                onDelete = { onAdminDeletePromo(promo.code) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Console Terminal Panel
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Terminal,
                                        contentDescription = null,
                                        tint = SuccessEmerald,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.admin_terminal_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ObsidianVoid)
                                        .border(1.dp, ObsidianOutline, RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    adminLogs.takeLast(12).forEach { entry ->
                                        Text(
                                            text = entry.text,
                                            fontFamily = MonoFontFamily,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp,
                                            color = when {
                                                entry.isError -> CrimsonAlert
                                                entry.isSuccess -> SuccessEmerald
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = consoleCommand,
                                        onValueChange = { consoleCommand = it },
                                        placeholder = {
                                            Text(
                                                text = stringResource(R.string.admin_terminal_placeholder),
                                                fontSize = 12.sp
                                            )
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SuccessEmerald,
                                            unfocusedBorderColor = ObsidianOutline,
                                            focusedContainerColor = ObsidianVoid,
                                            unfocusedContainerColor = ObsidianVoid
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_terminal_input")
                                    )

                                    OutlinedButton(
                                        onClick = {
                                            onRunConsoleCommand(consoleCommand)
                                            consoleCommand = ""
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .height(54.dp)
                                            .testTag("admin_terminal_run_button")
                                    ) {
                                        Text(
                                            text = "OK",
                                            color = SuccessEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerIdBalanceCard(
    config: BotConfig,
    onCopyId: () -> Unit,
    onRefresh: () -> Unit,
    onWithdrawGold: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(colors = listOf(cs.primary.copy(alpha = 0.55f), cs.outline))
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = null,
                            tint = cs.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${stringResource(R.string.player_id_label)}: ${config.currentPlayerId}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = MonoFontFamily,
                            color = cs.secondary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "${formatGoldNumber(config.currentBalance)} G",
                            style = MaterialTheme.typography.headlineMedium,
                            color = cs.onPrimaryContainer
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onCopyId,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("copy_player_id_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_icon),
                            tint = cs.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("refresh_balance_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant
                        )
                    }
                }
            }

            com.example.ui.components.WithdrawGoldButton(
                canWithdraw = config.canWithdrawGold,
                sellerHandle = config.formattedHandle,
                onClick = onWithdrawGold
            )
        }
    }
}

@Composable
private fun ActivePromoRow(
    promo: PromoCodeItem,
    onDelete: () -> Unit
) {
    val rewardText = if (promo.rewardType == PromoRewardType.GOLD) {
        "+${formatGoldNumber(promo.goldAmount)} G"
    } else {
        "Скидка -${promo.discountPercent}%"
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianVoid,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = promo.code,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = MonoFontFamily,
                    color = MoltenGoldBright
                )
                Text(
                    text = "$rewardText  |  Активаций: ${promo.currentUses}/${promo.maxUses}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_promo_${promo.code}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.cd_delete_promo),
                    tint = CrimsonAlert
                )
            }
        }
    }
}

@Composable
private fun RewardTypeChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) ObsidianElevated else ObsidianVoid)
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                color = if (selected) accent else ObsidianOutline,
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AdminTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MoltenGold,
            unfocusedBorderColor = ObsidianOutline,
            focusedContainerColor = ObsidianVoid,
            unfocusedContainerColor = ObsidianVoid
        ),
        modifier = modifier
    )
}
