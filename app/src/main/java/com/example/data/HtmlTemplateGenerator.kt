package com.example.data

import com.example.BuildConfig

object HtmlTemplateGenerator {

    fun buildOrderMessage(
        config: BotConfig,
        item: DonatePackage,
        paymentMethod: PaymentMethod,
        gameId: String,
        appliedPromo: PromoCodeItem?
    ): String {
        val discount = appliedPromo?.discountPercent ?: 0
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
                appendLine("Игровой ID / Ник: ${gameId.trim()}")
            }
            if (appliedPromo != null) {
                appendLine("Промокод: ${appliedPromo.code} (-${appliedPromo.discountPercent}%)")
            }
            append("Контакт продавца: ${config.formattedHandle}")
        }
    }

    fun generateHtml(
        config: BotConfig,
        supabaseUrl: String = BuildConfig.SUPABASE_URL,
        supabaseAnonKey: String = BuildConfig.SUPABASE_ANON_KEY
    ): String {
        val server = escapeHtml(config.serverName)
        val seller = escapeHtml(config.formattedHandle)
        val cleanHandle = escapeJs(config.cleanHandle)
        val resolvedUrl = escapeJs(supabaseUrl.trim().ifBlank { "https://YOUR_PROJECT.supabase.co" })
        val resolvedKey = escapeJs(supabaseAnonKey.trim().ifBlank { "YOUR_SUPABASE_ANON_KEY" })

        val promosJson = config.promoCodes.joinToString(separator = ",\n      ") { promo ->
            "\"${escapeJs(promo.code.uppercase())}\": ${promo.discountPercent}"
        }

        return """<!DOCTYPE html>
<html lang="ru">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <title>$server — Официальный донат</title>
  <script src="https://telegram.org/js/telegram-web-app.js"></script>
  <script src="https://cdn.jsdelivr.net/npm/@supabase/supabase-js@2"></script>
  <style>
    :root {
      --bg: #0B0D11;
      --surface: #12161F;
      --card: #171C27;
      --card-elevated: #1F2636;
      --border: #2B3548;
      --gold: #F5C04B;
      --gold-bright: #FFD87A;
      --gold-dim: rgba(245, 192, 75, 0.14);
      --cyan: #38BDF8;
      --cyan-dim: rgba(56, 189, 248, 0.14);
      --text: #F3F6FA;
      --muted: #93A1B8;
      --success: #22C55E;
      --danger: #EF4444;
    }

    * {
      box-sizing: border-box;
      margin: 0;
      padding: 0;
      -webkit-tap-highlight-color: transparent;
    }

    body {
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Inter, sans-serif;
      background: radial-gradient(circle at top right, rgba(245, 192, 75, 0.12), transparent 42%),
                  radial-gradient(circle at bottom left, rgba(56, 189, 248, 0.08), transparent 45%),
                  var(--bg);
      color: var(--text);
      min-height: 100vh;
      padding: 16px 14px 32px;
      line-height: 1.45;
    }

    .container {
      max-width: 520px;
      margin: 0 auto;
    }

    .hero {
      position: relative;
      background: linear-gradient(145deg, #1A202E 0%, #10141C 100%);
      border: 1px solid rgba(245, 192, 75, 0.32);
      border-radius: 20px;
      padding: 20px;
      overflow: hidden;
      margin-bottom: 16px;
    }

    .hero::before {
      content: "";
      position: absolute;
      inset: 0;
      background: linear-gradient(120deg, rgba(245, 192, 75, 0.12), transparent 55%);
      pointer-events: none;
    }

    .hero-top {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      margin-bottom: 14px;
    }

    .badge {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      background: var(--gold-dim);
      color: var(--gold-bright);
      border: 1px solid rgba(245, 192, 75, 0.35);
      border-radius: 999px;
      padding: 4px 11px;
      font-size: 11px;
      font-weight: 700;
      letter-spacing: 0.06em;
      text-transform: uppercase;
    }

    .brand-row {
      display: flex;
      align-items: center;
      gap: 12px;
      margin-bottom: 8px;
    }

    .emblem {
      width: 44px;
      height: 44px;
      border-radius: 12px;
      background: linear-gradient(145deg, rgba(245, 192, 75, 0.22), rgba(245, 192, 75, 0.05));
      border: 1px solid rgba(245, 192, 75, 0.45);
      display: grid;
      place-items: center;
      flex-shrink: 0;
    }

    h1 {
      font-size: 24px;
      font-weight: 800;
      letter-spacing: 0.04em;
      text-transform: uppercase;
      color: var(--text);
    }

    .subtitle {
      font-size: 13px;
      color: var(--muted);
    }

    .contact-bar {
      margin-top: 16px;
      padding: 12px 14px;
      border-radius: 14px;
      background: rgba(11, 13, 17, 0.72);
      border: 1px solid var(--border);
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 10px;
    }

    .contact-meta {
      display: flex;
      flex-direction: column;
      gap: 2px;
    }

    .contact-label {
      font-size: 11px;
      color: var(--muted);
      text-transform: uppercase;
      letter-spacing: 0.05em;
    }

    .contact-handle {
      font-size: 15px;
      font-weight: 700;
      color: var(--gold-bright);
    }

    .contact-btn {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      background: var(--gold);
      color: #161004;
      border: none;
      border-radius: 10px;
      padding: 9px 14px;
      font-size: 13px;
      font-weight: 700;
      text-decoration: none;
      cursor: pointer;
    }

    .tabs {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 8px;
      margin-bottom: 18px;
      background: var(--surface);
      padding: 5px;
      border-radius: 14px;
      border: 1px solid var(--border);
    }

    .tab-btn {
      background: transparent;
      color: var(--muted);
      border: none;
      border-radius: 10px;
      padding: 9px 8px;
      font-size: 13px;
      font-weight: 600;
      cursor: pointer;
      transition: all 0.18s ease;
    }

    .tab-btn.active {
      background: var(--card-elevated);
      color: var(--gold-bright);
      box-shadow: inset 0 0 0 1px rgba(245, 192, 75, 0.35);
    }

    .section-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin: 18px 0 10px;
    }

    .section-title {
      font-size: 13px;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.08em;
      color: var(--muted);
    }

    .grid {
      display: grid;
      grid-template-columns: 1fr;
      gap: 10px;
    }

    .card {
      background: var(--card);
      border: 1px solid var(--border);
      border-radius: 16px;
      padding: 15px 16px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      cursor: pointer;
      transition: transform 0.14s ease, border-color 0.18s ease;
    }

    .card:active {
      transform: scale(0.985);
    }

    .card.featured {
      border-color: rgba(245, 192, 75, 0.52);
      background: linear-gradient(135deg, rgba(245, 192, 75, 0.09) 0%, var(--card) 60%);
    }

    .card-left {
      display: flex;
      align-items: center;
      gap: 12px;
      min-width: 0;
    }

    .icon-box {
      width: 44px;
      height: 44px;
      border-radius: 12px;
      background: var(--gold-dim);
      border: 1px solid rgba(245, 192, 75, 0.25);
      display: grid;
      place-items: center;
      flex-shrink: 0;
    }

    .card-title-row {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
    }

    .card-title {
      font-size: 16px;
      font-weight: 700;
      color: var(--text);
    }

    .pill {
      font-size: 10px;
      font-weight: 700;
      letter-spacing: 0.06em;
      padding: 2px 7px;
      border-radius: 6px;
      background: var(--gold);
      color: #161004;
      text-transform: uppercase;
    }

    .card-sub {
      font-size: 12px;
      color: var(--muted);
      margin-top: 2px;
    }

    .price-col {
      text-align: right;
      flex-shrink: 0;
    }

    .price-rub {
      font-size: 16px;
      font-weight: 800;
      color: var(--gold-bright);
    }

    .price-stars {
      font-size: 12px;
      font-weight: 600;
      color: var(--cyan);
      margin-top: 2px;
    }

    .bot-card {
      flex-direction: column;
      align-items: stretch;
      gap: 14px;
      border-color: rgba(56, 189, 248, 0.42);
      background: linear-gradient(145deg, rgba(56, 189, 248, 0.11) 0%, #151B26 55%, rgba(245, 192, 75, 0.08) 100%);
    }

    .bot-top {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: 12px;
    }

    .bot-features {
      list-style: none;
      display: grid;
      gap: 6px;
      padding-top: 10px;
      border-top: 1px solid rgba(255, 255, 255, 0.08);
    }

    .bot-features li {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 12.5px;
      color: var(--muted);
    }

    .cta-full {
      width: 100%;
      border: none;
      border-radius: 12px;
      padding: 12px 16px;
      font-size: 14px;
      font-weight: 700;
      background: var(--gold);
      color: #161004;
      cursor: pointer;
    }

    .modal-backdrop {
      position: fixed;
      inset: 0;
      background: rgba(5, 7, 10, 0.78);
      backdrop-filter: blur(6px);
      display: none;
      align-items: flex-end;
      justify-content: center;
      z-index: 100;
      padding: 12px;
    }

    .modal-backdrop.open {
      display: flex;
    }

    .modal {
      width: 100%;
      max-width: 500px;
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 22px;
      padding: 20px;
      display: flex;
      flex-direction: column;
      gap: 14px;
    }

    .modal-head {
      display: flex;
      align-items: center;
      justify-content: space-between;
    }

    .modal-title {
      font-size: 18px;
      font-weight: 800;
    }

    .close-btn {
      width: 34px;
      height: 34px;
      border-radius: 10px;
      border: 1px solid var(--border);
      background: var(--card);
      color: var(--muted);
      cursor: pointer;
      display: grid;
      place-items: center;
    }

    .field-label {
      display: block;
      font-size: 12px;
      font-weight: 600;
      color: var(--muted);
      margin-bottom: 6px;
    }

    .input {
      width: 100%;
      padding: 11px 13px;
      border-radius: 11px;
      border: 1px solid var(--border);
      background: var(--bg);
      color: var(--text);
      font-size: 14px;
      outline: none;
    }

    .input:focus {
      border-color: var(--gold);
    }

    .promo-row {
      display: flex;
      gap: 8px;
    }

    .btn-secondary {
      background: var(--card-elevated);
      color: var(--text);
      border: 1px solid var(--border);
      border-radius: 11px;
      padding: 11px 14px;
      font-size: 13px;
      font-weight: 600;
      cursor: pointer;
      white-space: nowrap;
    }

    .summary-box {
      background: var(--card);
      border: 1px solid var(--border);
      border-radius: 14px;
      padding: 12px 14px;
      display: flex;
      align-items: center;
      justify-content: space-between;
    }

    .status-note {
      font-size: 12px;
      color: var(--muted);
    }

    .status-note.ok { color: var(--success); }
    .status-note.err { color: var(--danger); }

    .toast {
      position: fixed;
      left: 50%;
      bottom: 22px;
      transform: translateX(-50%);
      background: var(--card-elevated);
      color: var(--text);
      border: 1px solid rgba(245, 192, 75, 0.45);
      border-radius: 12px;
      padding: 10px 16px;
      font-size: 13px;
      font-weight: 600;
      display: none;
      z-index: 200;
    }
  </style>
</head>
<body>
  <div class="container">
    <section class="hero">
      <div class="hero-top">
        <span class="badge">Официальный донат</span>
        <span style="font-size:11px;color:var(--muted);font-weight:600;">STANDOFF 2 PRIVATE</span>
      </div>
      <div class="brand-row">
        <div class="emblem" aria-hidden="true">
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
            <path d="M12 2L4 5.5V11.8C4 16.9 7.4 21.1 12 22.5C16.6 21.1 20 16.9 20 11.8V5.5L12 2Z" stroke="#F5C04B" stroke-width="1.8"/>
            <path d="M9 8V16M15 8V16M9 12H15" stroke="#FFD87A" stroke-width="2" stroke-linecap="square"/>
          </svg>
        </div>
        <div>
          <h1>$server</h1>
          <div class="subtitle">Быстрое пополнение голды и подключение донат-бота</div>
        </div>
      </div>

      <div class="contact-bar">
        <div class="contact-meta">
          <span class="contact-label">По вопросам покупки писать</span>
          <span class="contact-handle">$seller</span>
        </div>
        <button class="contact-btn" onclick="openSellerDirect()">
          <svg width="15" height="15" viewBox="0 0 24 24" fill="none">
            <path d="M21 3L3 10.5L10 13.2L12.8 20L21 3Z" stroke="#161004" stroke-width="2" stroke-linejoin="round"/>
          </svg>
          Написать
        </button>
      </div>
    </section>

    <div class="tabs" role="tablist">
      <button class="tab-btn active" data-mode="all" onclick="setCurrencyMode('all', this)">Все цены</button>
      <button class="tab-btn" data-mode="rub" onclick="setCurrencyMode('rub', this)">Рубли</button>
      <button class="tab-btn" data-mode="stars" onclick="setCurrencyMode('stars', this)">Звёзды</button>
    </div>

    <div class="section-header">
      <span class="section-title">Пакеты голды</span>
      <span style="font-size:12px;color:var(--muted);">Выдача через $seller</span>
    </div>

    <div id="gold-list" class="grid"></div>

    <div class="section-header">
      <span class="section-title">Особое предложение</span>
    </div>

    <div id="bot-container"></div>
  </div>

  <div id="order-modal" class="modal-backdrop" onclick="if(event.target === this) closeModal()">
    <div class="modal">
      <div class="modal-head">
        <div>
          <div class="modal-title" id="m-title">Товар</div>
          <div class="subtitle" id="m-sub">$server</div>
        </div>
        <button class="close-btn" onclick="closeModal()" aria-label="Закрыть">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none">
            <path d="M6 6L18 18M18 6L6 18" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>
          </svg>
        </button>
      </div>

      <div>
        <label class="field-label">Способ оплаты</label>
        <div class="tabs" style="grid-template-columns:1fr 1fr;margin-bottom:0;">
          <button id="pay-rub-btn" class="tab-btn active" onclick="setModalPay('rub')">Рубли (₽)</button>
          <button id="pay-stars-btn" class="tab-btn" onclick="setModalPay('stars')">Telegram Звёзды</button>
        </div>
      </div>

      <div>
        <label class="field-label" for="game-id">Игровой ID или никнейм</label>
        <input id="game-id" class="input" type="text" placeholder="Например: 10492817" />
      </div>

      <div>
        <label class="field-label" for="promo-input">Промокод (если есть)</label>
        <div class="promo-row">
          <input id="promo-input" class="input" type="text" placeholder="Введите промокод" />
          <button class="btn-secondary" onclick="applyPromo()">Применить</button>
        </div>
        <div id="promo-status" class="status-note" style="margin-top:6px;"></div>
      </div>

      <div class="summary-box">
        <div>
          <div style="font-size:12px;color:var(--muted);">Итого к оплате</div>
          <div id="m-total" style="font-size:20px;font-weight:800;color:var(--gold-bright);">0 руб</div>
        </div>
        <div style="text-align:right;">
          <div style="font-size:11px;color:var(--muted);">Оплата через</div>
          <div style="font-size:14px;font-weight:700;color:var(--text);">$seller</div>
        </div>
      </div>

      <button class="cta-full" onclick="submitOrder()">Написать $seller и оформить</button>
    </div>
  </div>

  <div id="toast" class="toast"></div>

  <script>
    const CONFIG = {
      serverName: "${escapeJs(config.serverName)}",
      sellerHandle: "$cleanHandle",
      supabaseUrl: "$resolvedUrl",
      supabaseAnonKey: "$resolvedKey"
    };

    const LOCAL_PROMOS = {
      $promosJson
    };

    const PACKAGES = [
      { id: "gold_5000", title: "5 000 голды", sub: "Стартовый набор", rub: 39, stars: 15, type: "gold", badge: "" },
      { id: "gold_10000", title: "10 000 голды", sub: "Популярный выбор", rub: 59, stars: 30, type: "gold", badge: "ТОП" },
      { id: "gold_20000", title: "20 000 голды", sub: "Запас на редкие скины", rub: 99, stars: 50, type: "gold", badge: "" },
      { id: "gold_100000", title: "100 000 голды", sub: "Максимальная выгода", rub: 259, stars: 150, type: "gold", badge: "ВЫГОДНО", featured: true },
      { id: "donate_bot_promo", title: "Донат Бот С Созданием Промокодов", sub: "Готовый бот на HTML + Supabase", rub: 500, stars: 300, type: "bot", badge: "ПОД КЛЮЧ", featured: true }
    ];

    let currencyMode = "all";
    let selectedPkg = null;
    let modalPay = "rub";
    let activePromo = null;
    let supabaseClient = null;

    if (window.Telegram && window.Telegram.WebApp) {
      window.Telegram.WebApp.ready();
      window.Telegram.WebApp.expand();
    }

    if (
      window.supabase &&
      CONFIG.supabaseUrl.startsWith("https://") &&
      !CONFIG.supabaseUrl.includes("YOUR_PROJECT") &&
      CONFIG.supabaseAnonKey &&
      !CONFIG.supabaseAnonKey.includes("YOUR_SUPABASE")
    ) {
      supabaseClient = window.supabase.createClient(CONFIG.supabaseUrl, CONFIG.supabaseAnonKey);
    }

    function showToast(msg) {
      const el = document.getElementById("toast");
      el.textContent = msg;
      el.style.display = "block";
      clearTimeout(window.__toastTimer);
      window.__toastTimer = setTimeout(() => { el.style.display = "none"; }, 2600);
    }

    function goldSvg() {
      return '<svg width="22" height="22" viewBox="0 0 24 24" fill="none"><path d="M5 17L7.5 11H16.5L19 17H5Z" stroke="#F5C04B" stroke-width="1.8" stroke-linejoin="round"/><path d="M8.5 11L10.2 7H13.8L15.5 11" stroke="#FFD87A" stroke-width="1.8" stroke-linejoin="round"/></svg>';
    }

    function checkSvg() {
      return '<svg width="14" height="14" viewBox="0 0 24 24" fill="none"><path d="M5 12.5L9.5 17L19 7.5" stroke="#38BDF8" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg>';
    }

    function formatPriceHtml(pkg) {
      if (currencyMode === "rub") {
        return '<div class="price-rub">' + pkg.rub + ' руб</div>';
      }
      if (currencyMode === "stars") {
        return '<div class="price-stars" style="font-size:16px;font-weight:800;">' + pkg.stars + ' звезд</div>';
      }
      return '<div class="price-rub">' + pkg.rub + ' руб</div><div class="price-stars">' + pkg.stars + ' звезд</div>';
    }

    function renderCatalog() {
      const goldList = document.getElementById("gold-list");
      goldList.innerHTML = "";

      PACKAGES.filter(p => p.type === "gold").forEach(pkg => {
        const card = document.createElement("div");
        card.className = "card" + (pkg.featured ? " featured" : "");
        card.onclick = () => openOrder(pkg.id);
        card.innerHTML =
          '<div class="card-left">' +
            '<div class="icon-box">' + goldSvg() + '</div>' +
            '<div>' +
              '<div class="card-title-row">' +
                '<span class="card-title">' + pkg.title + '</span>' +
                (pkg.badge ? '<span class="pill">' + pkg.badge + '</span>' : '') +
              '</div>' +
              '<div class="card-sub">' + pkg.sub + '</div>' +
            '</div>' +
          '</div>' +
          '<div class="price-col">' + formatPriceHtml(pkg) + '</div>';
        goldList.appendChild(card);
      });

      const botPkg = PACKAGES.find(p => p.type === "bot");
      const botContainer = document.getElementById("bot-container");
      botContainer.innerHTML =
        '<div class="card bot-card" onclick="openOrder(\'' + botPkg.id + '\')">' +
          '<div class="bot-top">' +
            '<div>' +
              '<div class="card-title-row">' +
                '<span class="pill" style="background:var(--cyan);color:#041521;">' + botPkg.badge + '</span>' +
              '</div>' +
              '<div class="card-title" style="margin-top:6px;">' + botPkg.title + '</div>' +
              '<div class="card-sub">' + botPkg.sub + '</div>' +
            '</div>' +
            '<div class="price-col">' + formatPriceHtml(botPkg) + '</div>' +
          '</div>' +
          '<ul class="bot-features">' +
            '<li>' + checkSvg() + ' HTML витрина для Telegram Mini App</li>' +
            '<li>' + checkSvg() + ' Создание и проверка промокодов в Supabase</li>' +
            '<li>' + checkSvg() + ' Переход на оплату напрямую в @' + CONFIG.sellerHandle + '</li>' +
          '</ul>' +
          '<button class="cta-full" type="button">Заказать донат-бота</button>' +
        '</div>';
    }

    function setCurrencyMode(mode, btn) {
      currencyMode = mode;
      document.querySelectorAll(".tabs[role='tablist'] .tab-btn").forEach(b => b.classList.remove("active"));
      btn.classList.add("active");
      renderCatalog();
    }

    function openOrder(pkgId) {
      selectedPkg = PACKAGES.find(p => p.id === pkgId);
      activePromo = null;
      modalPay = currencyMode === "stars" ? "stars" : "rub";
      document.getElementById("m-title").textContent = selectedPkg.title;
      document.getElementById("promo-input").value = "";
      document.getElementById("promo-status").textContent = "";
      document.getElementById("promo-status").className = "status-note";
      updateModalButtons();
      updateModalTotal();
      document.getElementById("order-modal").classList.add("open");
    }

    function closeModal() {
      document.getElementById("order-modal").classList.remove("open");
    }

    function setModalPay(mode) {
      modalPay = mode;
      updateModalButtons();
      updateModalTotal();
    }

    function updateModalButtons() {
      document.getElementById("pay-rub-btn").classList.toggle("active", modalPay === "rub");
      document.getElementById("pay-stars-btn").classList.toggle("active", modalPay === "stars");
    }

    function getFinalAmount(base) {
      if (!activePromo) return base;
      return Math.max(1, Math.floor((base * (100 - activePromo.discount)) / 100));
    }

    function updateModalTotal() {
      if (!selectedPkg) return;
      const totalEl = document.getElementById("m-total");
      if (modalPay === "rub") {
        totalEl.textContent = getFinalAmount(selectedPkg.rub) + " руб";
      } else {
        totalEl.textContent = getFinalAmount(selectedPkg.stars) + " звезд";
      }
    }

    async function applyPromo() {
      const code = document.getElementById("promo-input").value.trim().toUpperCase();
      const status = document.getElementById("promo-status");
      if (!code) {
        activePromo = null;
        status.textContent = "";
        updateModalTotal();
        return;
      }

      if (supabaseClient) {
        try {
          const { data, error } = await supabaseClient
            .from("promo_codes")
            .select("code, discount_percent, max_uses, current_uses, is_active")
            .eq("code", code)
            .eq("is_active", true)
            .maybeSingle();

          if (!error && data && (data.max_uses === null || data.current_uses < data.max_uses)) {
            activePromo = { code: data.code, discount: data.discount_percent };
            status.textContent = "Промокод " + data.code + " применен: скидка " + data.discount_percent + "%";
            status.className = "status-note ok";
            updateModalTotal();
            return;
          }
        } catch (e) {
          // Fallback to local promo map
        }
      }

      if (LOCAL_PROMOS[code]) {
        activePromo = { code: code, discount: LOCAL_PROMOS[code] };
        status.textContent = "Промокод " + code + " применен: скидка " + LOCAL_PROMOS[code] + "%";
        status.className = "status-note ok";
      } else {
        activePromo = null;
        status.textContent = "Промокод не найден или неактивен";
        status.className = "status-note err";
      }
      updateModalTotal();
    }

    async function submitOrder() {
      if (!selectedPkg) return;
      const gameId = document.getElementById("game-id").value.trim();
      const amountRub = getFinalAmount(selectedPkg.rub);
      const amountStars = getFinalAmount(selectedPkg.stars);
      const tgUser = window.Telegram?.WebApp?.initDataUnsafe?.user?.username || "guest";

      if (supabaseClient) {
        try {
          await supabaseClient.from("orders").insert({
            telegram_username: tgUser,
            game_id: gameId || null,
            item_title: selectedPkg.title,
            payment_method: modalPay,
            amount_rub: amountRub,
            amount_stars: amountStars,
            promo_code: activePromo ? activePromo.code : null,
            status: "pending"
          });
        } catch (e) {
          // Continue to Telegram chat even if logging fails
        }
      }

      const sumText = modalPay === "rub" ? (amountRub + " руб") : (amountStars + " звезд");
      const msg = [
        "Заявка — " + CONFIG.serverName,
        "Товар: " + selectedPkg.title,
        "Оплата: " + sumText,
        gameId ? ("ID / Ник: " + gameId) : null,
        activePromo ? ("Промокод: " + activePromo.code + " (-" + activePromo.discount + "%)") : null
      ].filter(Boolean).join("\n");

      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(msg).catch(() => {});
      }

      const url = "https://t.me/" + CONFIG.sellerHandle + "?text=" + encodeURIComponent(msg);
      showToast("Переход к @" + CONFIG.sellerHandle);
      if (window.Telegram && window.Telegram.WebApp && window.Telegram.WebApp.openTelegramLink) {
        window.Telegram.WebApp.openTelegramLink(url);
      } else {
        window.open(url, "_blank");
      }
      closeModal();
    }

    function openSellerDirect() {
      const url = "https://t.me/" + CONFIG.sellerHandle;
      if (window.Telegram && window.Telegram.WebApp && window.Telegram.WebApp.openTelegramLink) {
        window.Telegram.WebApp.openTelegramLink(url);
      } else {
        window.open(url, "_blank");
      }
    }

    renderCatalog();
  </script>
</body>
</html>"""
    }

    fun generateSupabaseSql(config: BotConfig): String {
        val promoInserts = if (config.promoCodes.isEmpty()) {
            "-- Добавьте свои промокоды ниже:\n-- insert into public.promo_codes (code, discount_percent, max_uses) values ('HOLY10', 10, 100);"
        } else {
            config.promoCodes.joinToString("\n") { promo ->
                "insert into public.promo_codes (code, discount_percent, max_uses, is_active)\n" +
                    "values ('${promo.code.replace("'", "''").uppercase()}', ${promo.discountPercent}, 100, true)\n" +
                    "on conflict (code) do update set discount_percent = excluded.discount_percent, is_active = true;"
            }
        }

        return """-- =====================================================
-- ${config.serverName} | Supabase Schema (Orders & Promo Codes)
-- Продавец: ${config.formattedHandle}
-- =====================================================

-- 1. Таблица заявок на покупку
create table if not exists public.orders (
  id uuid primary key default gen_random_uuid(),
  telegram_username text,
  game_id text,
  item_title text not null,
  payment_method text not null check (payment_method in ('rub', 'stars')),
  amount_rub integer not null check (amount_rub > 0),
  amount_stars integer not null check (amount_stars > 0),
  promo_code text,
  status text not null default 'pending' check (status in ('pending', 'paid', 'delivered', 'cancelled')),
  created_at timestamptz not null default now()
);

-- 2. Таблица промокодов
create table if not exists public.promo_codes (
  code text primary key,
  discount_percent integer not null check (discount_percent between 1 and 90),
  max_uses integer,
  current_uses integer not null default 0,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

-- 3. Включение Row Level Security (RLS)
alter table public.orders enable row level security;
alter table public.promo_codes enable row level security;

-- Разрешаем HTML Mini App создавать новые заявки (только INSERT)
drop policy if exists "Allow insert orders from webapp" on public.orders;
create policy "Allow insert orders from webapp"
  on public.orders
  for insert
  to anon
  with check (status = 'pending');

-- Разрешаем чтение только активных промокодов для проверки скидки
drop policy if exists "Allow read active promo codes" on public.promo_codes;
create policy "Allow read active promo codes"
  on public.promo_codes
  for select
  to anon
  using (is_active = true);

-- 4. Безопасная RPC-функция для списания использования промокода
create or replace function public.redeem_promo_code(p_code text)
returns integer
language plpgsql
security definer
as ${'$'}${'$'}
declare
  v_discount integer;
begin
  update public.promo_codes
  set current_uses = current_uses + 1
  where code = upper(trim(p_code))
    and is_active = true
    and (max_uses is null or current_uses < max_uses)
  returning discount_percent into v_discount;

  return coalesce(v_discount, 0);
end;
${'$'}${'$'};

-- 5. Стартовые промокоды из конструктора
$promoInserts
"""
    }

    fun generateSetupGuide(config: BotConfig): String {
        return """Пошаговый запуск донат-бота ${config.serverName}

1. Настройка Supabase
- Создайте проект на supabase.com и откройте раздел SQL Editor.
- Вставьте скрипт из вкладки supabase.sql и нажмите Run (создадутся таблицы orders и promo_codes с RLS).
- В панели Secrets AI Studio укажите SUPABASE_URL и SUPABASE_ANON_KEY из раздела Project Settings -> API.
- Приложение и HTML-витрина автоматически подключатся к вашей базе Supabase.

2. Размещение HTML-страницы
- Скопируйте готовый код из вкладки index.html и сохраните как файл index.html.
- Загрузите файл на бесплатный HTTPS-хостинг: GitHub Pages, Vercel, Cloudflare Pages или Netlify.
- Получите прямую HTTPS-ссылку на вашу витрину.

3. Привязка к Telegram-боту
- Откройте @BotFather в Telegram и создайте бота командой /newbot.
- Откройте /mybots -> выберите бота -> Bot Settings -> Menu Button -> Configure menu button.
- Вставьте HTTPS-ссылку на ваш index.html и задайте название кнопки: Магазин.

4. Приём оплат
- Игрок выбирает пакет голды или донат-бота, вводит свой игровой ID и промокод.
- Заявка автоматически фиксируется в таблице orders в Supabase.
- Кнопка оформления сразу открывает диалог с ${config.formattedHandle} с готовым текстом заказа.
"""
    }

    private fun escapeHtml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    private fun escapeJs(input: String): String {
        return input
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "")
            .replace("\r", "")
    }
}
