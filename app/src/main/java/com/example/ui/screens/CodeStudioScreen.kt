package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BotConfig
import com.example.data.CodeTab
import com.example.data.SupabaseStatus
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MoltenGoldBright
import com.example.ui.theme.MoltenGoldContainer
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TacticalCyan

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodeStudioScreen(
    config: BotConfig,
    supabaseStatus: SupabaseStatus,
    supabaseHost: String,
    selectedTab: CodeTab,
    generatedHtml: String,
    generatedSql: String,
    setupGuide: String,
    onSelectTab: (CodeTab) -> Unit,
    onSyncSupabase: () -> Unit,
    onSaveSettings: (server: String, seller: String) -> Unit,
    onAddPromo: (code: String, discount: String) -> Boolean,
    onRemovePromo: (code: String) -> Unit,
    onCopyCode: (label: String, text: String) -> Unit,
    onShareCode: (title: String, text: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var serverName by remember { mutableStateOf(config.serverName) }
    var sellerUsername by remember { mutableStateOf(config.sellerUsername) }

    var newPromoCode by remember { mutableStateOf("") }
    var newPromoDiscount by remember { mutableStateOf("15") }

    LaunchedEffect(config.serverName, config.sellerUsername) {
        serverName = config.serverName
        sellerUsername = config.sellerUsername
    }

    val activeContent = when (selectedTab) {
        CodeTab.HTML -> generatedHtml
        CodeTab.SQL -> generatedSql
        CodeTab.GUIDE -> setupGuide
    }
    val activeLabel = when (selectedTab) {
        CodeTab.HTML -> stringResource(R.string.tab_html_code)
        CodeTab.SQL -> stringResource(R.string.tab_sql_code)
        CodeTab.GUIDE -> stringResource(R.string.tab_setup_guide)
    }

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
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.code_screen_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Подключение Supabase через Secrets, промокоды и готовый HTML",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "supabase_status_card") {
                SupabaseStatusCard(
                    status = supabaseStatus,
                    host = supabaseHost,
                    onSync = onSyncSupabase
                )
            }

            item(key = "bot_settings_card") {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Storage,
                                contentDescription = null,
                                tint = MoltenGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.code_settings_section),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudioTextField(
                                value = serverName,
                                onValueChange = { serverName = it },
                                label = stringResource(R.string.code_server_label),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_server_name")
                            )
                            StudioTextField(
                                value = sellerUsername,
                                onValueChange = { sellerUsername = it },
                                label = stringResource(R.string.code_seller_label),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_seller_username")
                            )
                        }

                        Button(
                            onClick = { onSaveSettings(serverName, sellerUsername) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MoltenGold,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_bot_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.code_save_settings),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item(key = "promo_builder_card") {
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
                            text = stringResource(R.string.promo_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioTextField(
                                value = newPromoCode,
                                onValueChange = { newPromoCode = it.uppercase() },
                                label = stringResource(R.string.promo_code_input),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("promo_code_field")
                            )
                            StudioTextField(
                                value = newPromoDiscount,
                                onValueChange = { newPromoDiscount = it.filter(Char::isDigit).take(2) },
                                label = stringResource(R.string.promo_discount_input),
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier
                                    .weight(0.75f)
                                    .testTag("promo_discount_field")
                            )
                            Button(
                                onClick = {
                                    if (onAddPromo(newPromoCode, newPromoDiscount)) {
                                        newPromoCode = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TacticalCyan,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("add_promo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.promo_add_button)
                                )
                            }
                        }

                        if (config.promoCodes.isEmpty()) {
                            Text(
                                text = stringResource(R.string.promo_empty_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                config.promoCodes.forEach { promo ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MoltenGoldContainer,
                                        border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.45f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                start = 10.dp,
                                                end = 4.dp,
                                                top = 4.dp,
                                                bottom = 4.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${promo.code}  -${promo.discountPercent}%",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MoltenGoldBright,
                                                fontFamily = MonoFontFamily
                                            )
                                            IconButton(
                                                onClick = { onRemovePromo(promo.code) },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .testTag("remove_promo_${promo.code}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = stringResource(R.string.cd_delete_promo),
                                                    tint = MoltenGoldBright,
                                                    modifier = Modifier.size(16.dp)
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

            item(key = "code_output_card") {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Code,
                                contentDescription = null,
                                tint = TacticalCyan,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Экспорт кода",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianVoid)
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(12.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val tabs = listOf(
                                CodeTab.HTML to stringResource(R.string.tab_html_code),
                                CodeTab.SQL to stringResource(R.string.tab_sql_code),
                                CodeTab.GUIDE to stringResource(R.string.tab_setup_guide)
                            )
                            tabs.forEach { (tab, title) ->
                                val active = tab == selectedTab
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (active) ObsidianElevated else Color.Transparent)
                                        .clickable { onSelectTab(tab) }
                                        .testTag("code_tab_${tab.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) MoltenGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onCopyCode(activeLabel, activeContent) },
                                shape = RoundedCornerShape(11.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MoltenGold,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("copy_active_code_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.action_copy))
                            }

                            OutlinedButton(
                                onClick = { onShareCode(activeLabel, activeContent) },
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(1.dp, ObsidianOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_active_code_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.action_share))
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianVoid)
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp)
                        ) {
                            Text(
                                text = activeContent,
                                fontFamily = MonoFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupabaseStatusCard(
    status: SupabaseStatus,
    host: String,
    onSync: () -> Unit
) {
    val (title, subtitle, accentColor, containerColor) = when (status) {
        is SupabaseStatus.Connected -> Quadruple(
            "Supabase подключён",
            "Хост: ${status.host} | Активных промокодов в базе: ${status.syncedPromoCount}",
            SuccessEmerald,
            SuccessContainer
        )
        is SupabaseStatus.Checking -> Quadruple(
            "Проверка подключения Supabase",
            "Хост: $host",
            TacticalCyan,
            ObsidianElevated
        )
        is SupabaseStatus.NeedsSchema -> Quadruple(
            "Supabase подключён, нужны таблицы",
            status.detail,
            MoltenGoldBright,
            MoltenGoldContainer
        )
        is SupabaseStatus.Error -> Quadruple(
            "Ошибка подключения Supabase",
            status.message,
            CrimsonAlert,
            CrimsonContainer
        )
        is SupabaseStatus.NotConfigured -> Quadruple(
            "Ожидание ключей в Secrets",
            "Добавьте SUPABASE_URL и SUPABASE_ANON_KEY в панели Secrets AI Studio",
            MoltenGoldBright,
            MoltenGoldContainer
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    when (status) {
                        is SupabaseStatus.Checking -> {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = TacticalCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        is SupabaseStatus.Connected -> {
                            Icon(
                                imageVector = Icons.Filled.CloudDone,
                                contentDescription = null,
                                tint = SuccessEmerald
                            )
                        }
                        is SupabaseStatus.NeedsSchema -> {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = MoltenGoldBright
                            )
                        }
                        is SupabaseStatus.Error -> {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = CrimsonAlert
                            )
                        }
                        is SupabaseStatus.NotConfigured -> {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MoltenGoldBright
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedButton(
                onClick = onSync,
                enabled = status !is SupabaseStatus.Checking,
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sync_supabase_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Проверить и синхронизировать Supabase")
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun StudioTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotEmpty()) {
            { Text(placeholder) }
        } else {
            null
        },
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
