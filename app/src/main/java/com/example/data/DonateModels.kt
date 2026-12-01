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
    HTML_PREVIEW,
    CODE_STUDIO
}

enum class CodeTab {
    HTML,
    SQL,
    GUIDE
}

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
    val discountPercent: Int
)

data class BotConfig(
    val serverName: String = "HolyProject",
    val sellerUsername: String = "@westlucky",
    val promoCodes: List<PromoCodeItem> = listOf(
        PromoCodeItem(code = "HOLY10", discountPercent = 10)
    )
) {
    val cleanHandle: String
        get() = sellerUsername.trim().removePrefix("@").ifBlank { "westlucky" }

    val formattedHandle: String
        get() = "@$cleanHandle"

    val telegramUrl: String
        get() = "https://t.me/$cleanHandle"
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
            subtitle = "Готовый Telegram-бот с админ-панелью промокодов и подключением базы Supabase",
            priceRub = 500,
            priceStars = 300,
            category = PackageCategory.BOT_SERVICE,
            badge = "ПОД КЛЮЧ",
            isFeatured = true,
            highlights = listOf(
                "HTML витрина Telegram Mini App под ваш проект",
                "Создание и управление промокодами со скидками",
                "Хранение заявок и промокодов в Supabase",
                "Передача контакта администратора на оплату"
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
