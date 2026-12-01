package com.example.ui.screens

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
import com.example.data.BotConfig
import com.example.data.CurrencyFilter
import com.example.data.DonatePackage
import com.example.data.HolyCatalog
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MoltenGoldBright
import com.example.ui.theme.MoltenGoldContainer
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalCyanContainer

@Composable
fun DonateStoreScreen(
    config: BotConfig,
    currencyFilter: CurrencyFilter,
    onFilterChange: (CurrencyFilter) -> Unit,
    onPackageClick: (DonatePackage) -> Unit,
    onOpenSellerTelegram: () -> Unit,
    onCopySellerHandle: () -> Unit,
    onCopyPlayerId: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
                StorePlayerStrip(
                    playerId = config.currentPlayerId,
                    balance = config.currentBalance,
                    onCopyId = { onCopyPlayerId(config.currentPlayerId) }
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
private fun StorePlayerStrip(
    playerId: String,
    balance: Long,
    onCopyId: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onCopyId)
            .testTag("store_player_id_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "ID: $playerId",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = com.example.ui.theme.MonoFontFamily,
                    color = TacticalCyan
                )
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = stringResource(R.string.cd_copy_icon),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MoltenGoldContainer,
                border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "${com.example.data.formatGoldNumber(balance)} G",
                    style = MaterialTheme.typography.labelLarge,
                    color = MoltenGoldBright,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianCard,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    MoltenGold.copy(alpha = 0.55f),
                    ObsidianOutline,
                    TacticalCyan.copy(alpha = 0.35f)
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
                                    ObsidianVoid.copy(alpha = 0.25f),
                                    ObsidianVoid.copy(alpha = 0.62f),
                                    ObsidianCard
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
                        color = MoltenGoldContainer.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MoltenGold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = MoltenGoldBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.badge_official_store),
                                style = MaterialTheme.typography.labelSmall,
                                color = MoltenGoldBright
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianVoid.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, ObsidianOutline)
                    ) {
                        Text(
                            text = "STANDOFF 2",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.server_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianVoid.copy(alpha = 0.85f))
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.contact_banner_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = config.formattedHandle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MoltenGoldBright,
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
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Button(
                        onClick = onOpenTelegram,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoltenGold,
                            contentColor = MaterialTheme.colorScheme.onPrimary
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
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ObsidianOutline),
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
                    targetValue = if (isSelected) ObsidianElevated else Color.Transparent,
                    label = "filter_bg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) MoltenGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    MoltenGold.copy(alpha = 0.42f),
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
    val borderBrush = if (donatePackage.isFeatured) {
        Brush.linearGradient(
            colors = listOf(MoltenGold, MoltenGoldBright.copy(alpha = 0.55f), ObsidianOutline)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(ObsidianOutline, ObsidianOutline)
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianCard,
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
                                colors = listOf(
                                    MoltenGold.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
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
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (donatePackage.badge != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MoltenGold
                            ) {
                                Text(
                                    text = donatePackage.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = donatePackage.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isFeatured) MoltenGoldContainer else ObsidianElevated
            )
            .border(
                width = 1.dp,
                color = if (isFeatured) MoltenGold.copy(alpha = 0.55f) else ObsidianOutline,
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(30.dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

            // Bottom gold bullion bar
            val baseBar = Path().apply {
                moveTo(w * 0.12f, h * 0.78f)
                lineTo(w * 0.24f, h * 0.52f)
                lineTo(w * 0.76f, h * 0.52f)
                lineTo(w * 0.88f, h * 0.78f)
                close()
            }
            drawPath(
                path = baseBar,
                color = MoltenGold.copy(alpha = if (isFeatured) 0.30f else 0.16f)
            )
            drawPath(
                path = baseBar,
                color = MoltenGold,
                style = stroke
            )

            // Top stacked bullion bar for tier 2+
            if (tierLevel >= 2) {
                val topBar = Path().apply {
                    moveTo(w * 0.26f, h * 0.50f)
                    lineTo(w * 0.36f, h * 0.26f)
                    lineTo(w * 0.64f, h * 0.26f)
                    lineTo(w * 0.74f, h * 0.50f)
                    close()
                }
                drawPath(
                    path = topBar,
                    color = MoltenGoldBright,
                    style = stroke
                )
            }

            // Crown facet lines for highest tiers
            if (tierLevel >= 3) {
                drawLine(
                    color = MoltenGoldBright,
                    start = Offset(w * 0.50f, h * 0.10f),
                    end = Offset(w * 0.50f, h * 0.20f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            if (tierLevel >= 4) {
                drawLine(
                    color = MoltenGoldBright,
                    start = Offset(w * 0.22f, h * 0.18f),
                    end = Offset(w * 0.30f, h * 0.25f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = MoltenGoldBright,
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
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        when (currencyFilter) {
            CurrencyFilter.ALL -> {
                Text(
                    text = "$priceRub руб",
                    style = MaterialTheme.typography.titleMedium,
                    color = MoltenGoldBright,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$priceStars звезд",
                    style = MaterialTheme.typography.labelMedium,
                    color = TacticalCyan
                )
            }
            CurrencyFilter.RUB -> {
                Text(
                    text = "$priceRub руб",
                    style = MaterialTheme.typography.titleLarge,
                    color = MoltenGoldBright,
                    fontWeight = FontWeight.Bold
                )
            }
            CurrencyFilter.STARS -> {
                Text(
                    text = "$priceStars звезд",
                    style = MaterialTheme.typography.titleLarge,
                    color = TacticalCyan,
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
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianCard,
        border = BorderStroke(
            width = 1.3.dp,
            brush = Brush.linearGradient(
                colors = listOf(TacticalCyan.copy(alpha = 0.65f), MoltenGold.copy(alpha = 0.55f))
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
                            TacticalCyan.copy(alpha = 0.10f),
                            ObsidianCard,
                            MoltenGold.copy(alpha = 0.08f)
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
                            .background(TacticalCyanContainer)
                            .border(1.dp, TacticalCyan.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = stringResource(R.string.cd_bot_icon),
                            tint = TacticalCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (donatePackage.badge != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = TacticalCyan
                            ) {
                                Text(
                                    text = donatePackage.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = donatePackage.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid.copy(alpha = 0.65f))
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(12.dp))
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
                            tint = TacticalCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = feature,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Button(
                onClick = onClick,
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoltenGold,
                    contentColor = MaterialTheme.colorScheme.onPrimary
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
