package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppColorTheme
import com.example.data.BotConfig
import com.example.data.CurrencyFilter
import com.example.data.DonatePackage
import com.example.data.HolyCatalog
import com.example.data.formatGoldNumber
import com.example.ui.components.ThemeColorPickerRow
import com.example.ui.components.WithdrawGoldButton
import com.example.ui.theme.MonoFontFamily

@Composable
fun DonateStoreScreen(
    config: BotConfig,
    currencyFilter: CurrencyFilter,
    onFilterChange: (CurrencyFilter) -> Unit,
    onPackageClick: (DonatePackage) -> Unit,
    onOpenSellerTelegram: () -> Unit,
    onCopySellerHandle: () -> Unit,
    onCopyPlayerId: (String) -> Unit,
    onWithdrawGold: () -> Unit,
    onSelectTheme: (AppColorTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    var showThemes by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWide = maxWidth >= 680.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "player_status_strip") {
                StorePlayerCard(
                    config = config,
                    showThemes = showThemes,
                    onToggleThemes = { showThemes = !showThemes },
                    onCopyId = { onCopyPlayerId(config.currentPlayerId) },
                    onWithdrawGold = onWithdrawGold,
                    onSelectTheme = onSelectTheme
                )
            }

            item(key = "hero_banner") {
                HeroServerCard(
                    config = config,
                    onOpenTelegram = onOpenSellerTelegram,
                    onCopyHandle = onCopySellerHandle
                )
            }

            item(key = "currency_filter") {
                CurrencyFilterBar(
                    selected = currencyFilter,
                    onSelected = onFilterChange
                )
            }

            item(key = "gold_section_header") {
                SectionHeaderRow(
                    title = stringResource(R.string.section_gold_packs),
                    meta = "Выдача через ${config.formattedHandle}"
                )
            }

            if (isWide) {
                item(key = "gold_grid") {
                    val chunks = HolyCatalog.goldPackages.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        chunks.forEachIndexed { rowIdx, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEachIndexed { colIdx, pkg ->
                                    val tierIndex = rowIdx * 2 + colIdx
                                    GoldPackageCard(
                                        donatePackage = pkg,
                                        tierLevel = tierIndex + 1,
                                        currencyFilter = currencyFilter,
                                        onClick = { onPackageClick(pkg) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            } else {
                HolyCatalog.goldPackages.forEachIndexed { index, pkg ->
                    item(key = pkg.id) {
                        GoldPackageCard(
                            donatePackage = pkg,
                            tierLevel = index + 1,
                            currencyFilter = currencyFilter,
                            onClick = { onPackageClick(pkg) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item(key = "special_section_header") {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeaderRow(
                    title = stringResource(R.string.section_special_offer),
                    meta = "Под ключ"
                )
            }

            HolyCatalog.specialPackages.forEach { specialPkg ->
                item(key = specialPkg.id) {
                    SpecialBotOfferCard(
                        donatePackage = specialPkg,
                        currencyFilter = currencyFilter,
                        onClick = { onPackageClick(specialPkg) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StorePlayerCard(
    config: BotConfig,
    showThemes: Boolean,
    onToggleThemes: () -> Unit,
    onCopyId: () -> Unit,
    onWithdrawGold: () -> Unit,
    onSelectTheme: (AppColorTheme) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCopyId)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("store_player_id_strip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = "ID: ${config.currentPlayerId}",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = MonoFontFamily,
                        color = cs.secondary
                    )
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_icon),
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = cs.primaryContainer,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${formatGoldNumber(config.currentBalance)} G",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleThemes,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("toggle_theme_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = "Выбор темы",
                            tint = if (showThemes) cs.primary else cs.onSurfaceVariant
                        )
                    }
                }
            }

            WithdrawGoldButton(
                canWithdraw = config.canWithdrawGold,
                sellerHandle = config.formattedHandle,
                onClick = onWithdrawGold
            )

            AnimatedVisibility(visible = showThemes) {
                ThemeColorPickerRow(
                    selectedTheme = config.selectedTheme,
                    onSelectTheme = onSelectTheme
                )
            }
        }
    }
}

@Composable
private fun HeroServerCard(
    config: BotConfig,
    onOpenTelegram: () -> Unit,
    onCopyHandle: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    cs.primary.copy(alpha = 0.55f),
                    cs.outline,
                    cs.secondary.copy(alpha = 0.35f)
                )
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(188.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_holyproject_1796156453694),
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    cs.background.copy(alpha = 0.25f),
                                    cs.background.copy(alpha = 0.62f),
                                    cs.surfaceVariant
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = cs.primaryContainer.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.badge_official_store),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onPrimaryContainer
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cs.background.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, cs.outline)
                    ) {
                        Text(
                            text = "STANDOFF 2",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = config.serverName.uppercase(),
                        style = MaterialTheme.typography.displaySmall,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.server_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.background.copy(alpha = 0.85f))
                    .border(1.dp, cs.outline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.contact_banner_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = config.formattedHandle,
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onCopyHandle,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("copy_seller_handle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_icon),
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Button(
                        onClick = onOpenTelegram,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_seller_telegram_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_telegram_icon),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.contact_open_telegram),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrencyFilterBar(
    selected: CurrencyFilter,
    onSelected: (CurrencyFilter) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val items = listOf(
                CurrencyFilter.ALL to stringResource(R.string.filter_all),
                CurrencyFilter.RUB to stringResource(R.string.filter_rub),
                CurrencyFilter.STARS to stringResource(R.string.filter_stars)
            )
            items.forEach { (filter, label) ->
                val isSelected = filter == selected
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) cs.surfaceContainerHigh else Color.Transparent,
                    label = "filter_bg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    label = "filter_text"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bgColor)
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    1.dp,
                                    cs.primary.copy(alpha = 0.45f),
                                    RoundedCornerShape(10.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelected(filter) }
                        .testTag("filter_${filter.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    meta: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = meta,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GoldPackageCard(
    donatePackage: DonatePackage,
    tierLevel: Int,
    currencyFilter: CurrencyFilter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val borderBrush = if (donatePackage.isFeatured) {
        Brush.linearGradient(
            colors = listOf(cs.primary, cs.onPrimaryContainer.copy(alpha = 0.55f), cs.outline)
        )
    } else {
        Brush.linearGradient(colors = listOf(cs.outline, cs.outline))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(if (donatePackage.isFeatured) 1.3.dp else 1.dp, borderBrush),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("package_card_${donatePackage.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (donatePackage.isFeatured) {
                        Modifier.background(
                            Brush.horizontalGradient(
                                colors = listOf(cs.primary.copy(alpha = 0.12f), Color.Transparent)
                            )
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GoldIngotEmblem(
                    tierLevel = tierLevel,
                    isFeatured = donatePackage.isFeatured
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = donatePackage.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (donatePackage.badge != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = cs.primary
                            ) {
                                Text(
                                    text = donatePackage.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = donatePackage.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                PriceColumn(
                    priceRub = donatePackage.priceRub,
                    priceStars = donatePackage.priceStars,
                    currencyFilter = currencyFilter
                )
            }
        }
    }
}

@Composable
private fun GoldIngotEmblem(
    tierLevel: Int,
    isFeatured: Boolean
) {
    val cs = MaterialTheme.colorScheme
    val primary = cs.primary
    val bright = cs.onPrimaryContainer

    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isFeatured) cs.primaryContainer else cs.surfaceContainerHigh)
            .border(
                width = 1.dp,
                color = if (isFeatured) primary.copy(alpha = 0.55f) else cs.outline,
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(30.dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

            val baseBar = Path().apply {
                moveTo(w * 0.12f, h * 0.78f)
                lineTo(w * 0.24f, h * 0.52f)
                lineTo(w * 0.76f, h * 0.52f)
                lineTo(w * 0.88f, h * 0.78f)
                close()
            }
            drawPath(path = baseBar, color = primary.copy(alpha = if (isFeatured) 0.30f else 0.16f))
            drawPath(path = baseBar, color = primary, style = stroke)

            if (tierLevel >= 2) {
                val topBar = Path().apply {
                    moveTo(w * 0.26f, h * 0.50f)
                    lineTo(w * 0.36f, h * 0.26f)
                    lineTo(w * 0.64f, h * 0.26f)
                    lineTo(w * 0.74f, h * 0.50f)
                    close()
                }
                drawPath(path = topBar, color = bright, style = stroke)
            }

            if (tierLevel >= 3) {
                drawLine(
                    color = bright,
                    start = Offset(w * 0.50f, h * 0.10f),
                    end = Offset(w * 0.50f, h * 0.20f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            if (tierLevel >= 4) {
                drawLine(
                    color = bright,
                    start = Offset(w * 0.22f, h * 0.18f),
                    end = Offset(w * 0.30f, h * 0.25f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = bright,
                    start = Offset(w * 0.78f, h * 0.18f),
                    end = Offset(w * 0.70f, h * 0.25f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun PriceColumn(
    priceRub: Int,
    priceStars: Int,
    currencyFilter: CurrencyFilter
) {
    val cs = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        when (currencyFilter) {
            CurrencyFilter.ALL -> {
                Text(
                    text = "$priceRub руб",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$priceStars звезд",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.secondary
                )
            }
            CurrencyFilter.RUB -> {
                Text(
                    text = "$priceRub руб",
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
            CurrencyFilter.STARS -> {
                Text(
                    text = "$priceStars звезд",
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.secondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SpecialBotOfferCard(
    donatePackage: DonatePackage,
    currencyFilter: CurrencyFilter,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(
            width = 1.3.dp,
            brush = Brush.linearGradient(
                colors = listOf(cs.secondary.copy(alpha = 0.65f), cs.primary.copy(alpha = 0.55f))
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("package_card_${donatePackage.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            cs.secondary.copy(alpha = 0.10f),
                            cs.surfaceVariant,
                            cs.primary.copy(alpha = 0.08f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(cs.secondaryContainer)
                            .border(1.dp, cs.secondary.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = stringResource(R.string.cd_bot_icon),
                            tint = cs.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (donatePackage.badge != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = cs.secondary
                            ) {
                                Text(
                                    text = donatePackage.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSecondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = donatePackage.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = cs.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                PriceColumn(
                    priceRub = donatePackage.priceRub,
                    priceStars = donatePackage.priceStars,
                    currencyFilter = currencyFilter
                )
            }

            if (donatePackage.subtitle.isNotBlank()) {
                Text(
                    text = donatePackage.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.background.copy(alpha = 0.65f))
                    .border(1.dp, cs.outline, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                donatePackage.highlights.forEach { feature ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = cs.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = feature,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface
                        )
                    }
                }
            }

            Button(
                onClick = onClick,
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("order_donate_bot_button")
            ) {
                Text(
                    text = stringResource(R.string.action_buy),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
