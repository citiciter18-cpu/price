package com.example.data

enum class CurrencyFilter {
    ALL,
    RUB,
    STARS
}

enum class PaymentMethod {
    RUB,
    STARS
}

enum class PackageCategory {
    GOLD,
    BOT_SERVICE
}

enum class AppDestination {
    STORE,
    PROMO
}

enum class PromoRewardType {
    GOLD,
    DISCOUNT
}

enum class AppColorTheme(val displayName: String) {
    GOLD("Золото"),
    CYBER("Кибер"),
    CRIMSON("Кримсон"),
    EMERALD("Изумруд"),
    AMETHYST("Аметист")
}

const val WITHDRAW_MIN_GOLD = 10_000L

data class DonatePackage(
    val id: String,
    val title: String,
    val shortValue: String,
    val subtitle: String,
    val priceRub: Int,
    val priceStars: Int,
    val category: PackageCategory,
    val badge: String? = null,
    val isFeatured: Boolean = false,
    val highlights: List<String> = emptyList()
)

data class PromoCodeItem(
    val code: String,
    val rewardType: PromoRewardType = PromoRewardType.GOLD,
    val goldAmount: Long = 0L,
    val discountPercent: Int = 0,
    val maxUses: Int = 100,
    val currentUses: Int = 0
)

data class PlayerAccount(
    val playerId: String,
    val nickname: String = "Игрок",
    val goldBalance: Long = 0L
)

data class AdminLogEntry(
    val text: String,
    val isError: Boolean = false,
    val isSuccess: Boolean = false
)

data class BotConfig(
    val serverName: String = "HolyProject",
    val sellerUsername: String = "@westlucky",
    val currentPlayerId: String = "10482915",
    val players: Map<String, Long> = mapOf("10482915" to 0L),
    val promoCodes: List<PromoCodeItem> = emptyList(),
    val redeemedByPlayer: Set<String> = emptySet(),
    val selectedTheme: AppColorTheme = AppColorTheme.GOLD
) {
    val cleanHandle: String
        get() = sellerUsername.trim().removePrefix("@").ifBlank { "westlucky" }

    val formattedHandle: String
        get() = "@$cleanHandle"

    val currentBalance: Long
        get() = players[currentPlayerId] ?: 0L

    val canWithdrawGold: Boolean
        get() = currentBalance >= WITHDRAW_MIN_GOLD
}

object HolyCatalog {
    val packages: List<DonatePackage> = listOf(
        DonatePackage(
            id = "gold_5000",
            title = "5 000 голды",
            shortValue = "5 000 G",
            subtitle = "Стартовый набор на приватке",
            priceRub = 39,
            priceStars = 15,
            category = PackageCategory.GOLD
        ),
        DonatePackage(
            id = "gold_10000",
            title = "10 000 голды",
            shortValue = "10 000 G",
            subtitle = "Оптимальный выбор для инвентаря",
            priceRub = 59,
            priceStars = 30,
            category = PackageCategory.GOLD,
            badge = "ПОПУЛЯРНЫЙ"
        ),
        DonatePackage(
            id = "gold_20000",
            title = "20 000 голды",
            shortValue = "20 000 G",
            subtitle = "Запас на кейсы и редкие скины",
            priceRub = 99,
            priceStars = 50,
            category = PackageCategory.GOLD
        ),
        DonatePackage(
            id = "gold_100000",
            title = "100 000 голды",
            shortValue = "100 000 G",
            subtitle = "Максимальный объём по лучшей цене за 1000 G",
            priceRub = 259,
            priceStars = 150,
            category = PackageCategory.GOLD,
            badge = "ВЫГОДНО",
            isFeatured = true
        ),
        DonatePackage(
            id = "donate_bot_promo",
            title = "Донат Бот с созданием промокодов",
            shortValue = "BOT + PROMO",
            subtitle = "",
            priceRub = 500,
            priceStars = 300,
            category = PackageCategory.BOT_SERVICE,
            badge = "ПОД КЛЮЧ",
            isFeatured = true,
            highlights = listOf(
                "1. Выдается бот для создания промокодов для приватки HolyProject",
                "2. Выдача любых скинов",
                "3. Есть небольшие правила, подробности в ЛС"
            )
        )
    )

    val goldPackages: List<DonatePackage>
        get() = packages.filter { it.category == PackageCategory.GOLD }

    val specialPackages: List<DonatePackage>
        get() = packages.filter { it.category == PackageCategory.BOT_SERVICE }
}

fun calculateDiscountedPrice(basePrice: Int, discountPercent: Int): Int {
    if (discountPercent <= 0) return basePrice
    val clamped = discountPercent.coerceIn(1, 90)
    return ((basePrice * (100 - clamped)) / 100.0).toInt().coerceAtLeast(1)
}

fun formatGoldNumber(amount: Long): String {
    val negative = amount < 0
    val digits = kotlin.math.abs(amount).toString()
    val grouped = digits.reversed().chunked(3).joinToString(" ").reversed()
    return if (negative) "-$grouped" else grouped
}

fun buildOrderMessage(
    config: BotConfig,
    item: DonatePackage,
    paymentMethod: PaymentMethod,
    gameId: String,
    appliedPromo: PromoCodeItem?
): String {
    val discount = if (appliedPromo?.rewardType == PromoRewardType.DISCOUNT) {
        appliedPromo.discountPercent
    } else {
        0
    }
    val finalRub = calculateDiscountedPrice(item.priceRub, discount)
    val finalStars = calculateDiscountedPrice(item.priceStars, discount)
    val priceLine = when (paymentMethod) {
        PaymentMethod.RUB -> "$finalRub руб"
        PaymentMethod.STARS -> "$finalStars звезд"
    }
    val paymentName = when (paymentMethod) {
        PaymentMethod.RUB -> "Рубли"
        PaymentMethod.STARS -> "Telegram Звёзды"
    }

    return buildString {
        appendLine("Заявка на покупку — ${config.serverName}")
        appendLine("Товар: ${item.title}")
        appendLine("Способ оплаты: $paymentName")
        appendLine("Сумма: $priceLine")
        if (gameId.isNotBlank()) {
            appendLine("Игровой ID: ${gameId.trim()}")
        }
        if (appliedPromo != null && discount > 0) {
            appendLine("Промокод: ${appliedPromo.code} (-$discount%)")
        }
        append("Контакт продавца: ${config.formattedHandle}")
    }
}

fun buildWithdrawMessage(config: BotConfig): String {
    return buildString {
        appendLine("Заявка на вывод голды — ${config.serverName}")
        appendLine("Игровой ID: ${config.currentPlayerId}")
        appendLine("Сумма к выводу: ${formatGoldNumber(config.currentBalance)} голды")
        append("Контакт администратора: ${config.formattedHandle}")
    }
}
