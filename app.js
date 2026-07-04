const iconPaths = {
  menu: '<path d="M4 7h16M4 12h16M4 17h16"/>',
  cash: '<rect x="3" y="6" width="18" height="13" rx="2"/><path d="M7 10h6M7 14h3M17 10v5"/>',
  warehouse: '<path d="m3 9 9-5 9 5-9 5-9-5Z"/><path d="m3 9 9 5 9-5M3 9v7l9 5 9-5V9M12 14v7"/>',
  admin: '<path d="M12 3 4 7v5c0 5 3.4 8.4 8 9 4.6-.6 8-4 8-9V7l-8-4Z"/><path d="m9 12 2 2 4-4"/>',
  user: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
  report: '<path d="M4 19V9M10 19V5M16 19v-7M22 19H2"/>',
  users: '<path d="M16 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="8.5" cy="7" r="4"/><path d="M20 8v6M23 11h-6"/>',
  log: '<path d="M9 11h6M9 15h4"/><path d="M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2Z"/><path d="M9 3v4h6V3"/>',
  expense: '<circle cx="12" cy="12" r="9"/><path d="M16 8h-5a2 2 0 1 0 0 4h2a2 2 0 1 1 0 4H8M12 6v12"/>',
  settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .34 1.88l.06.06-2.83 2.83-.06-.06A1.7 1.7 0 0 0 15 19.4a1.7 1.7 0 0 0-1 .6 1.7 1.7 0 0 0-.4 1.1V21h-4v-.09A1.7 1.7 0 0 0 8.6 19.4a1.7 1.7 0 0 0-1.88.34l-.06.06-2.83-2.83.06-.06A1.7 1.7 0 0 0 4.2 15a1.7 1.7 0 0 0-.6-1 1.7 1.7 0 0 0-1.1-.4H2v-4h.5a1.7 1.7 0 0 0 1.7-1.1 1.7 1.7 0 0 0-.34-1.88l-.06-.06 2.83-2.83.06.06A1.7 1.7 0 0 0 8.6 4.2a1.7 1.7 0 0 0 1-.6A1.7 1.7 0 0 0 10 2.5V2h4v.5a1.7 1.7 0 0 0 1.1 1.7 1.7 1.7 0 0 0 1.88-.34l.06-.06 2.83 2.83-.06.06A1.7 1.7 0 0 0 19.4 8.6a1.7 1.7 0 0 0 .6 1 1.7 1.7 0 0 0 1.1.4h.5v4h-.5a1.7 1.7 0 0 0-1.7 1Z"/>',
  bell: '<path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9"/><path d="M10 21h4"/>',
  help: '<circle cx="12" cy="12" r="9"/><path d="M9.5 9a2.7 2.7 0 1 1 3.4 2.6c-.9.3-1.4.8-1.4 1.9M12 17h.01"/>',
  calendar: '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M16 3v4M8 3v4M3 10h18"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  search: '<circle cx="11" cy="11" r="7"/><path d="m20 20-4-4"/>',
  filter: '<path d="M4 6h16M7 12h10M10 18h4"/>',
  grid: '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>',
  list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
  more: '<circle cx="5" cy="12" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="19" cy="12" r="1"/>',
  cart: '<circle cx="9" cy="20" r="1"/><circle cx="18" cy="20" r="1"/><path d="M2 3h3l2.4 11.2a2 2 0 0 0 2 1.6h7.9a2 2 0 0 0 2-1.6L21 7H6"/>',
  card: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M3 10h18"/>',
  banknote: '<rect x="3" y="6" width="18" height="12" rx="2"/><circle cx="12" cy="12" r="2"/><path d="M7 9h.01M17 15h.01"/>',
  split: '<path d="M8 3H5a2 2 0 0 0-2 2v3M16 21h3a2 2 0 0 0 2-2v-3M21 8V5a2 2 0 0 0-2-2h-3M3 16v3a2 2 0 0 0 2 2h3"/><circle cx="12" cy="12" r="3"/>',
  lock: '<rect x="4" y="10" width="16" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/>',
  unlock: '<rect x="4" y="10" width="16" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 7.5-2"/>',
  check: '<path d="m5 12 4 4L19 6"/>',
  x: '<path d="m6 6 12 12M18 6 6 18"/>',
  arrowUp: '<path d="m18 15-6-6-6 6"/>',
  arrowRight: '<path d="M5 12h14M13 6l6 6-6 6"/>',
  download: '<path d="M12 3v12M7 10l5 5 5-5M5 21h14"/>',
  edit: '<path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L8 18l-4 1 1-4Z"/>',
  phone: '<path d="M22 16.9v3a2 2 0 0 1-2.2 2 19.8 19.8 0 0 1-8.6-3.1 19.4 19.4 0 0 1-6-6A19.8 19.8 0 0 1 2.1 4.2 2 2 0 0 1 4.1 2h3a2 2 0 0 1 2 1.7c.1.9.3 1.8.7 2.6a2 2 0 0 1-.5 2.1L8 9.7a16 16 0 0 0 6 6l1.3-1.3a2 2 0 0 1 2.1-.5c.8.4 1.7.6 2.6.7a2 2 0 0 1 2 2.3Z"/>',
  mail: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="m3 7 9 6 9-6"/>',
  telegram: '<path d="m22 2-7 20-4-7-7-4Z"/><path d="M22 2 11 15"/>',
  eye: '<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12Z"/><circle cx="12" cy="12" r="3"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  alert: '<path d="M10.3 3.7 2.6 17a2 2 0 0 0 1.7 3h15.4a2 2 0 0 0 1.7-3L13.7 3.7a2 2 0 0 0-3.4 0Z"/><path d="M12 9v4M12 17h.01"/>',
  sparkles: '<path d="m12 3-1.2 3.8L7 8l3.8 1.2L12 13l1.2-3.8L17 8l-3.8-1.2ZM5 15l-.7 2.3L2 18l2.3.7L5 21l.7-2.3L8 18l-2.3-.7ZM19 13l-.6 1.9-1.9.6 1.9.6.6 1.9.6-1.9 1.9-.6-1.9-.6Z"/>',
  logout: '<path d="M10 17l5-5-5-5M15 12H3"/><path d="M14 3h5a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-5"/>',
  trash: '<path d="M3 6h18M8 6V4h8v2M6 6l1 15h10l1-15M10 11v6M14 11v6"/>',
  receipt: '<path d="M5 3h14v18l-2-1.5L15 21l-3-1.5L9 21l-2-1.5L5 21Z"/><path d="M9 8h6M9 12h6M9 16h3"/>',
};

function icon(name, size = 18) {
  return `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${iconPaths[name] || ""}</svg>`;
}

const products = [
  { id: 1, brand: "Maison Francis Kurkdjian", name: "Baccarat Rouge 540", volume: "70 мл", price: 148000, cost: 102000, stock: 8, sku: "MFK-BR540-70", bg: "#ead9d7", bottle: "#a9494e", cap: "#a5a09c", category: "Унисекс", notes: "Шафран, жасмин, амбра, белый кедр" },
  { id: 2, brand: "Tom Ford", name: "Lost Cherry", volume: "50 мл", price: 119000, cost: 82500, stock: 3, sku: "TF-LC-50", bg: "#ecd6d4", bottle: "#8e1e27", cap: "#5b171e", category: "Женский", notes: "Вишня, горький миндаль, роза, бобы тонка" },
  { id: 3, brand: "Creed", name: "Aventus", volume: "100 мл", price: 156000, cost: 110000, stock: 12, sku: "CR-AV-100", bg: "#dfe4e4", bottle: "#363c40", cap: "#272a2c", category: "Мужской", notes: "Ананас, бергамот, берёза, мускус" },
  { id: 4, brand: "Byredo", name: "Bal d'Afrique", volume: "100 мл", price: 107000, cost: 76000, stock: 6, sku: "BY-BDA-100", bg: "#eee6d8", bottle: "#e4d6b6", cap: "#242321", category: "Унисекс", notes: "Бергамот, нероли, фиалка, ветивер" },
  { id: 5, brand: "Le Labo", name: "Santal 33", volume: "100 мл", price: 132000, cost: 94000, stock: 2, sku: "LL-S33-100", bg: "#e9e3d7", bottle: "#d5c9aa", cap: "#302c28", category: "Унисекс", notes: "Сандал, кардамон, ирис, кожа" },
  { id: 6, brand: "Diptyque", name: "Fleur de Peau", volume: "75 мл", price: 98000, cost: 68500, stock: 9, sku: "DP-FDP-75", bg: "#e4e2da", bottle: "#ccc5ad", cap: "#252525", category: "Унисекс", notes: "Мускус, ирис, амбретта, розовый перец" },
  { id: 7, brand: "Kilian", name: "Angels' Share", volume: "50 мл", price: 141000, cost: 99000, stock: 4, sku: "KL-AS-50", bg: "#eadfcf", bottle: "#a96a37", cap: "#9a7b59", category: "Унисекс", notes: "Коньяк, корица, дуб, пралине" },
  { id: 8, brand: "Amouage", name: "Guidance", volume: "100 мл", price: 164000, cost: 115000, stock: 7, sku: "AM-GD-100", bg: "#e5ddd7", bottle: "#af8d82", cap: "#bcb5ab", category: "Женский", notes: "Груша, шафран, роза, сандал" },
];

const state = {
  page: "cash",
  role: "ADMIN",
  sidebarOpen: false,
  shiftOpen: true,
  shiftOpenedAt: "09:04",
  cart: [],
  payment: "card",
  productQuery: "",
  inventoryQuery: "",
  inventoryFilter: "all",
  inventoryView: "grid",
  notificationsOpen: false,
  requests: [
    { id: 1, initials: "ДС", name: "Данияр Сулейменов", contact: "+7 777 432 18 06 · TRADER", color: "#e7e0d2" },
    { id: 2, initials: "АК", name: "Алина Ким", contact: "@alina.k · TRADER", color: "#dce8e3" },
    { id: 3, initials: "МА", name: "Мадина Асанова", contact: "+7 701 845 20 11 · ADMIN", color: "#e8dadd" },
  ],
  expenses: [
    { id: 1, category: "Аренда", comment: "Аренда бутика за июнь", amount: 420000, author: "Айгерим Н.", date: "25 июн, 10:20" },
    { id: 2, category: "Упаковка", comment: "Фирменные пакеты, 200 шт.", amount: 86000, author: "Айгерим Н.", date: "24 июн, 16:45" },
    { id: 3, category: "Доставка", comment: "Курьерские расходы", amount: 23500, author: "Мади С.", date: "24 июн, 13:10" },
  ],
};

const pageMeta = {
  cash: ["Продажи", "Касса"],
  warehouse: ["Каталог", "Склад"],
  admin: ["Управление", "Админ-панель"],
  reports: ["Аналитика", "Отчёты"],
  workers: ["Команда", "Работники"],
  expenses: ["Финансы", "Расходы"],
  log: ["Безопасность", "Журнал действий"],
  settings: ["Система", "Настройки"],
  profile: ["Аккаунт", "Личный кабинет"],
};

function money(value) {
  return new Intl.NumberFormat("ru-RU").format(value) + " ₸";
}

function initials(name) {
  return name
    .split(" ")
    .map((part) => part[0])
    .slice(0, 2)
    .join("");
}

function render() {
  const app = document.getElementById("app");
  app.innerHTML = `
    <div class="app-shell">
      ${state.sidebarOpen ? '<div class="sidebar-scrim" data-action="close-sidebar"></div>' : ""}
      ${renderSidebar()}
      <main class="main">
        ${renderTopbar()}
        <div class="content">${renderPage()}</div>
      </main>
      ${state.notificationsOpen ? renderNotifications() : ""}
    </div>
  `;
}

function renderSidebar() {
  const mainNav = [
    ["cash", "cash", "Касса"],
    ["warehouse", "warehouse", "Склад"],
    ...(state.role === "ADMIN" ? [["admin", "admin", "Админка", state.requests.length]] : []),
    ["profile", "user", "Личный кабинет"],
  ];
  const adminNav = [
    ["reports", "report", "Отчёты"],
    ["workers", "users", "Работники"],
    ["expenses", "expense", "Расходы"],
    ["log", "log", "Журнал действий"],
    ["settings", "settings", "Настройки"],
  ];
  const navItem = ([page, ico, label, badge]) => `
    <button class="nav-item ${state.page === page ? "active" : ""}" data-page="${page}">
      ${icon(ico, 18)}
      <span>${label}</span>
      ${badge ? `<b class="nav-badge">${badge}</b>` : ""}
    </button>`;

  return `
    <aside class="sidebar ${state.sidebarOpen ? "open" : ""}">
      <div class="brand">
        <div class="brand-mark">BP</div>
        <div class="brand-copy"><strong>BAY Parfume</strong><span>operations</span></div>
      </div>
      <nav class="nav-wrap">
        <div class="nav-label">Рабочее пространство</div>
        ${mainNav.map(navItem).join("")}
        ${
          state.role === "ADMIN"
            ? `<div class="nav-label">Управление</div>${adminNav.map(navItem).join("")}`
            : ""
        }
      </nav>
      <div class="sidebar-user">
        <div class="avatar">АН</div>
        <div class="sidebar-user-copy">
          <strong>Айгерим Нурланова</strong>
          <span>${state.role === "ADMIN" ? "Администратор" : "Продавец-консультант"}</span>
        </div>
        <button class="sidebar-role-toggle" data-action="toggle-role" title="Сменить демо-роль">
          ${icon("more", 14)}
        </button>
      </div>
    </aside>`;
}

function renderTopbar() {
  const [section, title] = pageMeta[state.page] || pageMeta.cash;
  return `
    <header class="topbar">
      <button class="icon-btn mobile-menu" data-action="toggle-sidebar" aria-label="Меню">${icon("menu")}</button>
      <div class="breadcrumb">
        <small>${section}</small>
        <strong>${title}</strong>
      </div>
      <div class="topbar-actions">
        <div class="date-chip">${icon("calendar", 14)} 25 июня 2026</div>
        <button class="icon-btn" data-action="help" aria-label="Помощь">${icon("help", 17)}</button>
        <button class="icon-btn" data-action="notifications" aria-label="Уведомления">
          ${icon("bell", 17)}<span class="notification-dot"></span>
        </button>
      </div>
    </header>`;
}

function renderPage() {
  switch (state.page) {
    case "warehouse":
      return renderWarehouse();
    case "admin":
      return state.role === "ADMIN" ? renderAdmin() : renderCash();
    case "reports":
      return renderReports();
    case "workers":
      return renderWorkers();
    case "expenses":
      return renderExpenses();
    case "log":
      return renderLog();
    case "settings":
      return renderSettings();
    case "profile":
      return renderProfile();
    default:
      return renderCash();
  }
}

function renderCash() {
  const filtered = products.filter((p) =>
    `${p.brand} ${p.name}`.toLowerCase().includes(state.productQuery.toLowerCase()),
  );
  return `
    <div class="page-head">
      <div>
        <h1 class="page-title">Новая продажа</h1>
        <p class="page-subtitle">Выберите аромат, добавьте его в чек и примите оплату. Остатки обновятся автоматически.</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-secondary" data-action="shift-report">${icon("receipt", 15)} Отчёт смены</button>
        <button class="btn ${state.shiftOpen ? "btn-danger" : "btn-primary"}" data-action="toggle-shift">
          ${icon(state.shiftOpen ? "lock" : "unlock", 15)} ${state.shiftOpen ? "Закрыть кассу" : "Открыть кассу"}
        </button>
      </div>
    </div>
    <div class="shift-banner ${state.shiftOpen ? "" : "closed"}">
      <div class="shift-state-icon">${icon(state.shiftOpen ? "check" : "lock", 18)}</div>
      <div class="shift-copy">
        <strong>${state.shiftOpen ? "Кассовая смена открыта" : "Кассовая смена закрыта"}</strong>
        <span>${state.shiftOpen ? `Открыла Айгерим Нурланова в ${state.shiftOpenedAt} · В кассе 125 000 ₸` : "Откройте смену, чтобы начать продажи"}</span>
      </div>
      ${state.shiftOpen ? '<span class="status">Активна</span>' : '<span class="status neutral">Неактивна</span>'}
    </div>
    <div class="cash-layout">
      <section>
        <div class="catalog-toolbar">
          <div class="search-field">${icon("search", 16)}<input id="product-search" value="${state.productQuery}" placeholder="Найти парфюм по названию или бренду…" /></div>
          <select class="select" aria-label="Категория"><option>Все категории</option><option>Унисекс</option><option>Женские</option><option>Мужские</option></select>
        </div>
        <div class="product-grid">
          ${filtered.map((p) => renderProductCard(p)).join("") || renderEmptySearch()}
        </div>
      </section>
      ${renderCart()}
    </div>`;
}

function renderProductCard(p) {
  return `
    <article class="product-card" data-action="add-to-cart" data-id="${p.id}">
      <div class="product-visual" style="--visual-bg:${p.bg}">
        <span class="stock-tag ${p.stock <= 3 ? "low" : ""}">${p.stock <= 3 ? `Мало · ${p.stock}` : `${p.stock} шт.`}</span>
        <div class="bottle" style="--bottle-color:${p.bottle};--cap-color:${p.cap}"></div>
      </div>
      <div class="product-info">
        <div class="product-brand">${p.brand}</div>
        <div class="product-name">${p.name}</div>
        <div class="product-meta"><span class="product-volume">${p.volume}</span><strong class="product-price">${money(p.price)}</strong></div>
      </div>
    </article>`;
}

function renderEmptySearch() {
  return `<div class="card" style="grid-column:1/-1">${renderEmpty("search", "Ничего не найдено", "Попробуйте изменить запрос или выбрать другую категорию.")}</div>`;
}

function renderCart() {
  const count = state.cart.reduce((sum, item) => sum + item.qty, 0);
  const subtotal = state.cart.reduce((sum, item) => sum + item.price * item.qty, 0);
  return `
    <aside class="card cart-card">
      <div class="card-head">
        <div><h2 class="card-title">Текущий чек</h2><div class="card-kicker">${state.shiftOpen ? "Смена № 0428" : "Касса закрыта"}</div></div>
        <span class="cart-count">${count}</span>
      </div>
      ${
        state.cart.length
          ? `<div class="cart-list">${state.cart.map(renderCartLine).join("")}</div>`
          : renderEmpty("cart", "Чек пока пуст", "Нажмите на карточку аромата, чтобы добавить его в продажу.")
      }
      <div class="cart-summary">
        <div class="summary-line"><span>Позиций</span><strong>${count}</strong></div>
        <div class="summary-line"><span>Скидка</span><strong>0 ₸</strong></div>
        <div class="summary-line total"><span>К оплате</span><strong>${money(subtotal)}</strong></div>
        <div class="payment-types">
          <button class="pay-type ${state.payment === "card" ? "active" : ""}" data-payment="card">${icon("card", 15)}Карта</button>
          <button class="pay-type ${state.payment === "cash" ? "active" : ""}" data-payment="cash">${icon("banknote", 15)}Наличные</button>
          <button class="pay-type ${state.payment === "split" ? "active" : ""}" data-payment="split">${icon("split", 15)}Смешанная</button>
        </div>
        <button class="btn btn-primary" data-action="checkout" ${!state.cart.length || !state.shiftOpen ? "disabled" : ""}>${icon("check", 15)} Провести продажу</button>
      </div>
    </aside>`;
}

function renderCartLine(item) {
  return `
    <div class="cart-line">
      <div class="cart-thumb" style="--visual-bg:${item.bg}"><div class="cart-mini-bottle" style="--bottle-color:${item.bottle}"></div></div>
      <div class="cart-line-copy"><strong>${item.name}</strong><span>${item.volume} · ${money(item.price)}</span></div>
      <div class="qty-control">
        <button data-action="decrease-qty" data-id="${item.id}">−</button>
        <span>${item.qty}</span>
        <button data-action="increase-qty" data-id="${item.id}">+</button>
      </div>
    </div>`;
}

function renderEmpty(ico, title, text) {
  return `<div class="empty-state"><div><div class="empty-icon">${icon(ico, 21)}</div><strong>${title}</strong><p>${text}</p></div></div>`;
}

function renderWarehouse() {
  const filtered = products.filter((p) => {
    const matchesQuery = `${p.brand} ${p.name} ${p.sku}`.toLowerCase().includes(state.inventoryQuery.toLowerCase());
    const matchesFilter =
      state.inventoryFilter === "all" ||
      (state.inventoryFilter === "low" && p.stock <= 3) ||
      (state.inventoryFilter === "women" && p.category === "Женский") ||
      (state.inventoryFilter === "men" && p.category === "Мужской") ||
      (state.inventoryFilter === "unisex" && p.category === "Унисекс");
    return matchesQuery && matchesFilter;
  });
  const stockValue = products.reduce((sum, p) => sum + p.cost * p.stock, 0);
  return `
    <div class="page-head">
      <div>
        <h1 class="page-title">Склад парфюмов</h1>
        <p class="page-subtitle">Актуальные остатки, закупочные цены и карточки товаров в одном каталоге.</p>
      </div>
      ${
        state.role === "ADMIN"
          ? `<div class="page-actions"><button class="btn btn-secondary" data-action="export">${icon("download", 15)} Экспорт</button><button class="btn btn-primary" data-action="add-product">${icon("plus", 15)} Добавить парфюм</button></div>`
          : ""
      }
    </div>
    <div class="stats-grid">
      ${statCard("warehouse", "Всего позиций", products.length, "54 флакона на складе")}
      ${statCard("expense", "Стоимость склада", money(stockValue), "По закупочной стоимости")}
      ${statCard("alert", "Низкий остаток", products.filter((p) => p.stock <= 3).length, "Требуют внимания", "down")}
      ${statCard("arrowUp", "Продано за месяц", "126 шт.", "+18% к маю")}
    </div>
    <div class="inventory-controls">
      <div class="search-field">${icon("search", 16)}<input id="inventory-search" value="${state.inventoryQuery}" placeholder="Поиск по названию, бренду или SKU…" /></div>
      <div class="segmented">
        ${[
          ["all", "Все"],
          ["low", "Мало"],
          ["women", "Женские"],
          ["men", "Мужские"],
          ["unisex", "Унисекс"],
        ]
          .map(([value, label]) => `<button class="segment ${state.inventoryFilter === value ? "active" : ""}" data-inventory-filter="${value}">${label}</button>`)
          .join("")}
      </div>
      <div class="view-toggle">
        <button class="icon-btn ${state.inventoryView === "grid" ? "active" : ""}" data-view="grid">${icon("grid", 16)}</button>
        <button class="icon-btn ${state.inventoryView === "list" ? "active" : ""}" data-view="list">${icon("list", 16)}</button>
      </div>
    </div>
    ${
      state.inventoryView === "grid"
        ? `<div class="inventory-grid">${filtered.map(renderInventoryCard).join("") || renderEmptySearch()}</div>`
        : renderInventoryTable(filtered)
    }`;
}

function statCard(ico, label, value, foot, trend = "") {
  return `
    <div class="stat-card">
      <div class="stat-top"><span class="stat-label">${label}</span><span class="stat-icon">${icon(ico, 16)}</span></div>
      <div class="stat-value">${value}</div>
      <div class="stat-foot">${trend ? `<span class="trend ${trend}">${icon(trend === "down" ? "alert" : "arrowUp", 10)}</span>` : ""}${foot}</div>
    </div>`;
}

function renderInventoryCard(p) {
  return `
    <article class="inventory-card" data-action="product-detail" data-id="${p.id}">
      <div class="product-visual" style="--visual-bg:${p.bg}">
        <span class="stock-tag ${p.stock <= 3 ? "low" : ""}">${p.stock <= 3 ? "Низкий остаток" : "В наличии"}</span>
        <div class="bottle" style="--bottle-color:${p.bottle};--cap-color:${p.cap}"></div>
      </div>
      <div class="inventory-card-body">
        <div class="inventory-card-top">
          <div><div class="product-brand">${p.brand}</div><h3>${p.name}</h3></div>
          <button class="more-btn">${icon("more", 16)}</button>
        </div>
        <div class="inventory-specs">
          <div class="spec"><span>Остаток</span><strong>${p.stock} шт.</strong></div>
          <div class="spec"><span>Цена</span><strong>${money(p.price)}</strong></div>
          <div class="spec"><span>Объём</span><strong>${p.volume}</strong></div>
          <div class="spec"><span>SKU</span><strong>${p.sku}</strong></div>
        </div>
      </div>
    </article>`;
}

function renderInventoryTable(list) {
  return `
    <div class="card inventory-table-wrap table-scroll">
      <table class="data-table">
        <thead><tr><th>Товар</th><th>Категория</th><th>SKU</th><th>Остаток</th><th>Закупка</th><th>Цена</th><th>Статус</th></tr></thead>
        <tbody>
          ${list
            .map(
              (p) => `<tr data-action="product-detail" data-id="${p.id}">
                <td><div class="table-product"><div class="cart-thumb" style="--visual-bg:${p.bg}"><div class="cart-mini-bottle" style="--bottle-color:${p.bottle}"></div></div><div><strong>${p.name}</strong><span>${p.brand}</span></div></div></td>
                <td>${p.category}</td><td>${p.sku}</td><td><strong>${p.stock} шт.</strong></td><td>${money(p.cost)}</td><td><strong>${money(p.price)}</strong></td>
                <td><span class="status ${p.stock <= 3 ? "danger" : ""}">${p.stock <= 3 ? "Мало" : "В наличии"}</span></td>
              </tr>`,
            )
            .join("")}
        </tbody>
      </table>
    </div>`;
}

function renderAdmin() {
  return `
    <div class="page-head">
      <div><h1 class="page-title">Добрый день, Айгерим</h1><p class="page-subtitle">Система работает штатно. Ниже — главное, что требует вашего внимания сегодня.</p></div>
      <div class="page-actions"><button class="btn btn-secondary" data-page="log">${icon("log", 15)} Журнал</button><button class="btn btn-primary" data-action="add-product">${icon("plus", 15)} Новый парфюм</button></div>
    </div>
    <section class="admin-hero">
      <div class="admin-hero-copy"><div class="eyebrow">BAY Parfume · Operations</div><h2>Сегодня выручка выше плана на 12%</h2><p>Команда провела 18 продаж. Самый популярный аромат дня — Baccarat Rouge 540.</p></div>
      <div class="hero-metric"><span>Выручка сегодня</span><strong>1 284 000 ₸</strong><span style="margin-top:7px;color:#cfe1d5">↗ +17% к среднему</span></div>
    </section>
    <div class="stats-grid">
      ${statCard("cash", "Продажи сегодня", "18", "+3 к вчерашнему дню", "up")}
      ${statCard("expense", "Средний чек", "71 333 ₸", "+8,4% за неделю", "up")}
      ${statCard("warehouse", "Остатки", "54 шт.", "8 товарных позиций")}
      ${statCard("alert", "Требуют внимания", "5", "3 заявки · 2 остатка", "down")}
    </div>
    <div class="dashboard-grid">
      <div class="card">
        <div class="card-head"><div><h2 class="card-title">Быстрые действия</h2><div class="card-kicker">Частые операции администратора</div></div></div>
        <div class="card-body"><div class="quick-grid">
          ${quickCard("plus", "Добавить парфюм", "Новая карточка товара", "add-product")}
          ${quickCard("users", "Работники", "Доступы и роли", null, "workers")}
          ${quickCard("expense", "Добавить расход", "Зафиксировать затраты", "add-expense")}
          ${quickCard("report", "Отчёт за день", "Продажи и прибыль", null, "reports")}
          ${quickCard("log", "Журнал действий", "События системы", null, "log")}
          ${quickCard("settings", "Настройки", "Telegram и уведомления", null, "settings")}
        </div></div>
      </div>
      <div class="card">
        <div class="card-head"><div><h2 class="card-title">Последние события</h2><div class="card-kicker">Обновляется в реальном времени</div></div><button class="btn btn-ghost btn-sm" data-page="log">Все</button></div>
        ${renderActivityList()}
      </div>
    </div>
    <div class="card" style="margin-top:18px">
      <div class="card-head"><div><h2 class="card-title">Заявки на регистрацию</h2><div class="card-kicker">Поступили через Telegram Bot</div></div><span class="status info">${state.requests.length} новых</span></div>
      <div class="requests-list">
        ${
          state.requests.length
            ? state.requests.map(renderRequest).join("")
            : `<div style="padding:12px">${renderEmpty("check", "Все заявки обработаны", "Новые регистрации появятся здесь автоматически.")}</div>`
        }
      </div>
    </div>`;
}

function quickCard(ico, title, text, action, page) {
  return `<button class="quick-card" ${action ? `data-action="${action}"` : ""} ${page ? `data-page="${page}"` : ""}><span class="quick-icon">${icon(ico, 18)}</span><span class="quick-copy"><strong>${title}</strong><span>${text}</span></span>${icon("arrowRight", 14)}</button>`;
}

function renderActivityList() {
  const activity = [
    ["cash", "Продажа на 148 000 ₸", "Мади С. · Baccarat Rouge 540", "7 мин"],
    ["warehouse", "Остаток снижен до 2 шт.", "Le Labo · Santal 33", "24 мин"],
    ["expense", "Добавлен расход 23 500 ₸", "Курьерские расходы", "1 ч"],
    ["user", "Вход в систему", "Айгерим Нурланова", "2 ч"],
  ];
  return `<div class="activity-list">${activity
    .map(
      ([ico, title, sub, time]) => `<div class="activity-row"><div class="activity-icon">${icon(ico, 14)}</div><div class="activity-copy"><strong>${title}</strong><span>${sub}</span></div><time class="activity-time">${time}</time></div>`,
    )
    .join("")}</div>`;
}

function renderRequest(r) {
  return `<div class="request-row"><div class="avatar" style="background:${r.color}">${r.initials}</div><div class="request-copy"><strong>${r.name}</strong><span>${r.contact}</span></div><div class="request-actions"><button class="btn btn-secondary btn-sm" data-action="reject-user" data-id="${r.id}">${icon("x", 13)} Отклонить</button><button class="btn btn-primary btn-sm" data-action="approve-user" data-id="${r.id}">${icon("check", 13)} Подтвердить</button></div></div>`;
}

function renderReports() {
  return `
    <div class="page-head">
      <div><h1 class="page-title">Отчёты и аналитика</h1><p class="page-subtitle">Продажи, прибыль и эффективность команды за выбранный период.</p></div>
      <div class="page-actions"><select class="select"><option>Последние 7 дней</option><option>Этот месяц</option><option>Этот квартал</option></select><button class="btn btn-secondary" data-action="export">${icon("download", 15)} Экспорт PDF</button></div>
    </div>
    <div class="stats-grid">
      ${statCard("cash", "Выручка", "5 846 000 ₸", "+14,2% за период", "up")}
      ${statCard("report", "Валовая прибыль", "1 924 000 ₸", "Маржа 32,9%", "up")}
      ${statCard("receipt", "Количество продаж", "83", "+11 продаж", "up")}
      ${statCard("expense", "Расходы", "529 500 ₸", "9,1% от выручки")}
    </div>
    <div class="report-grid">
      <div class="card chart-card">
        <div class="card-head"><div><h2 class="card-title">Динамика выручки</h2><div class="card-kicker">18–24 июня 2026</div></div><span class="status">+14,2%</span></div>
        <div class="card-body">${renderChart()}</div>
      </div>
      <div class="card">
        <div class="card-head"><div><h2 class="card-title">Топ ароматов</h2><div class="card-kicker">По сумме продаж</div></div></div>
        <div class="ranking-list">
          ${[
            ["Baccarat Rouge 540", "6 продаж", "888 000 ₸"],
            ["Creed Aventus", "5 продаж", "780 000 ₸"],
            ["Lost Cherry", "5 продаж", "595 000 ₸"],
            ["Angels' Share", "4 продажи", "564 000 ₸"],
            ["Santal 33", "3 продажи", "396 000 ₸"],
          ]
            .map(([name, count, value], i) => `<div class="ranking-row"><span class="rank">${i + 1}</span><div class="ranking-copy"><strong>${name}</strong><span>${count}</span></div><strong class="ranking-value">${value}</strong></div>`)
            .join("")}
        </div>
      </div>
    </div>
    <div class="card" style="margin-top:18px">
      <div class="card-head"><div><h2 class="card-title">Продажи за сегодня</h2><div class="card-kicker">Детализация по чекам</div></div><button class="btn btn-ghost btn-sm">${icon("filter", 13)} Фильтры</button></div>
      <div class="table-scroll"><table class="data-table"><thead><tr><th>Время</th><th>Чек</th><th>Продавец</th><th>Позиций</th><th>Оплата</th><th>Сумма</th></tr></thead><tbody>
        ${[
          ["14:42", "#0428-018", "Мади С.", "1", "Карта", "148 000 ₸"],
          ["14:05", "#0428-017", "Алина К.", "2", "Карта", "226 000 ₸"],
          ["13:31", "#0428-016", "Мади С.", "1", "Наличные", "107 000 ₸"],
          ["12:48", "#0428-015", "Алина К.", "1", "Карта", "156 000 ₸"],
          ["11:26", "#0428-014", "Мади С.", "2", "Смешанная", "239 000 ₸"],
        ].map((r) => `<tr>${r.map((c, i) => `<td>${i === 5 ? `<strong>${c}</strong>` : c}</td>`).join("")}</tr>`).join("")}
      </tbody></table></div>
    </div>`;
}

function renderChart() {
  return `
    <div class="chart-wrap">
      <svg class="chart-svg" viewBox="0 0 700 220" preserveAspectRatio="none">
        <defs><linearGradient id="areaGradient" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#702d3b" stop-opacity=".2"/><stop offset="100%" stop-color="#702d3b" stop-opacity="0"/></linearGradient></defs>
        <line class="chart-grid-line" x1="0" y1="30" x2="700" y2="30"/><line class="chart-grid-line" x1="0" y1="90" x2="700" y2="90"/><line class="chart-grid-line" x1="0" y1="150" x2="700" y2="150"/><line class="chart-grid-line" x1="0" y1="210" x2="700" y2="210"/>
        <path class="chart-area" d="M0 174 C55 160 64 142 110 147 S177 183 225 148 S287 99 340 112 S410 139 458 105 S524 59 575 78 S643 42 700 48 L700 220 L0 220Z"/>
        <path class="chart-line" d="M0 174 C55 160 64 142 110 147 S177 183 225 148 S287 99 340 112 S410 139 458 105 S524 59 575 78 S643 42 700 48"/>
        <circle class="chart-dot" cx="0" cy="174" r="4"/><circle class="chart-dot" cx="110" cy="147" r="4"/><circle class="chart-dot" cx="225" cy="148" r="4"/><circle class="chart-dot" cx="340" cy="112" r="4"/><circle class="chart-dot" cx="458" cy="105" r="4"/><circle class="chart-dot" cx="575" cy="78" r="4"/><circle class="chart-dot" cx="700" cy="48" r="4"/>
      </svg>
    </div>
    <div class="chart-labels"><span>18 июн</span><span>19 июн</span><span>20 июн</span><span>21 июн</span><span>22 июн</span><span>23 июн</span><span>24 июн</span></div>`;
}

function renderWorkers() {
  const workers = [
    ["АН", "Айгерим Нурланова", "ADMIN", "1 284 000 ₸", "18", true],
    ["МС", "Мади Сейдахмет", "TRADER", "764 000 ₸", "11", true],
    ["АК", "Алина Ким", "TRADER", "520 000 ₸", "7", true],
    ["ЕР", "Ерлан Рахимов", "TRADER", "—", "0", false],
  ];
  return `
    <div class="page-head">
      <div><h1 class="page-title">Работники</h1><p class="page-subtitle">Управление доступами, ролями и статусами сотрудников.</p></div>
      <div class="page-actions"><button class="btn btn-secondary" data-action="invite">${icon("telegram", 15)} Пригласить</button></div>
    </div>
    <div class="workers-grid">
      ${workers
        .map(
          ([ini, name, role, sales, checks, active]) => `<article class="worker-card">
            <div class="worker-top"><div class="worker-avatar">${ini}</div><div class="worker-copy"><strong>${name}</strong><span>${role === "ADMIN" ? "Администратор" : "Продавец-консультант"}</span></div><button class="more-btn">${icon("more", 16)}</button></div>
            <div style="margin-top:13px"><span class="status ${active ? "" : "danger"}">${active ? "Активен" : "Отключён"}</span></div>
            <div class="worker-stats"><div class="worker-stat"><span>Продажи сегодня</span><strong>${sales}</strong></div><div class="worker-stat"><span>Чеков</span><strong>${checks}</strong></div></div>
            <div style="display:flex;gap:7px;margin-top:13px"><button class="btn btn-secondary btn-sm" style="flex:1">${icon("edit", 12)} Изменить</button><button class="btn ${active ? "btn-danger" : "btn-primary"} btn-sm" data-action="toggle-worker">${icon(active ? "lock" : "unlock", 12)} ${active ? "Отключить" : "Включить"}</button></div>
          </article>`,
        )
        .join("")}
    </div>
    <div class="card" style="margin-top:18px">
      <div class="card-head"><div><h2 class="card-title">Заявки через Telegram</h2><div class="card-kicker">Ожидают решения администратора</div></div><span class="status info">${state.requests.length}</span></div>
      <div class="requests-list">${state.requests.length ? state.requests.map(renderRequest).join("") : renderEmpty("check", "Заявок нет", "Все входящие регистрации обработаны.")}</div>
    </div>`;
}

function renderExpenses() {
  const total = state.expenses.reduce((sum, e) => sum + e.amount, 0);
  return `
    <div class="page-head">
      <div><h1 class="page-title">Расходы</h1><p class="page-subtitle">Учёт операционных расходов и контроль затрат бизнеса.</p></div>
      <div class="page-actions"><button class="btn btn-secondary" data-action="export">${icon("download", 15)} Экспорт</button><button class="btn btn-primary" data-action="add-expense">${icon("plus", 15)} Добавить расход</button></div>
    </div>
    <div class="stats-grid">
      ${statCard("expense", "Расходы в июне", money(total), "3 операции")}
      ${statCard("cash", "Доля от выручки", "9,1%", "В пределах плана")}
      ${statCard("calendar", "План на месяц", "680 000 ₸", `Осталось ${money(680000 - total)}`)}
      ${statCard("arrowUp", "Крупнейшая статья", "Аренда", "79,3% всех расходов")}
    </div>
    <div class="card">
      <div class="card-head"><div><h2 class="card-title">История расходов</h2><div class="card-kicker">Июнь 2026</div></div><button class="btn btn-ghost btn-sm">${icon("filter", 13)} Фильтры</button></div>
      <div class="table-scroll"><table class="data-table"><thead><tr><th>Дата</th><th>Категория</th><th>Комментарий</th><th>Добавил</th><th>Сумма</th><th></th></tr></thead><tbody>
        ${state.expenses.map((e) => `<tr><td>${e.date}</td><td><span class="status neutral">${e.category}</span></td><td>${e.comment}</td><td>${e.author}</td><td><strong>${money(e.amount)}</strong></td><td><button class="more-btn">${icon("more", 15)}</button></td></tr>`).join("")}
      </tbody></table></div>
    </div>`;
}

function renderLog() {
  const logs = [
    ["14:42:18", "Продажа", "Мади Сейдахмет", "Проведена продажа #0428-018 на 148 000 ₸", "info"],
    ["14:42:17", "Склад", "Система", "Остаток Baccarat Rouge 540 изменён: 9 → 8", ""],
    ["13:10:04", "Расход", "Айгерим Нурланова", "Добавлен расход «Курьерские расходы» на 23 500 ₸", "warning"],
    ["11:24:31", "Пользователь", "Айгерим Нурланова", "Подтверждена регистрация Алины Ким", ""],
    ["10:08:02", "Безопасность", "Система", "Попытка входа отключённого пользователя: erlan.r", "danger"],
    ["09:04:12", "Касса", "Айгерим Нурланова", "Открыта кассовая смена №0428, начальный остаток 125 000 ₸", "info"],
    ["08:52:43", "Авторизация", "Айгерим Нурланова", "Успешный вход в систему", ""],
  ];
  return `
    <div class="page-head">
      <div><h1 class="page-title">Журнал действий</h1><p class="page-subtitle">Неизменяемая история ключевых операций и событий безопасности.</p></div>
      <div class="page-actions"><button class="btn btn-secondary" data-action="export">${icon("download", 15)} Скачать CSV</button></div>
    </div>
    <div class="card">
      <div class="card-head"><div style="display:flex;gap:10px;flex:1"><div class="search-field" style="max-width:330px;flex:1">${icon("search", 15)}<input placeholder="Поиск по событиям…" /></div><select class="select"><option>Все типы</option><option>Продажи</option><option>Склад</option><option>Безопасность</option></select></div><span class="status neutral">Сегодня · 128 событий</span></div>
      <div class="table-scroll"><table class="data-table"><thead><tr><th>Время</th><th>Тип</th><th>Пользователь</th><th>Действие</th><th>IP-адрес</th></tr></thead><tbody>
        ${logs.map(([time, type, user, action, status]) => `<tr><td>${time}</td><td><span class="status ${status}">${type}</span></td><td>${user}</td><td>${action}</td><td>10.24.8.${Math.floor(Math.random() * 80 + 10)}</td></tr>`).join("")}
      </tbody></table></div>
    </div>`;
}

function renderSettings() {
  return `
    <div class="page-head"><div><h1 class="page-title">Настройки</h1><p class="page-subtitle">Параметры компании, уведомлений и интеграции с Telegram.</p></div><div class="page-actions"><button class="btn btn-primary" data-action="save-settings">${icon("check", 15)} Сохранить</button></div></div>
    <div class="profile-layout">
      <div class="card form-card">
        <div class="form-section"><h3>Telegram Bot</h3><p>Канал регистрации и системных уведомлений</p>
          <div class="setting-row"><span class="quick-icon">${icon("telegram", 18)}</span><div class="setting-copy"><strong>@bay_parfume_bot</strong><span>Подключён · работает штатно</span></div><span class="status">Онлайн</span></div>
        </div>
        <div class="form-section"><h3>Уведомления</h3><p>Какие события отправлять администраторам</p>
          <div class="settings-list">
            ${[
              ["Новая регистрация", "Заявка от пользователя Telegram", true],
              ["Закрытие кассы", "Итог смены и расхождения", true],
              ["Низкий остаток", "Когда остаётся 3 флакона", true],
              ["Новый расход", "Каждая новая операция", true],
              ["Вход пользователя", "Успешные авторизации", false],
            ]
              .map(([t, s, on]) => `<div class="setting-row"><div class="setting-copy"><strong>${t}</strong><span>${s}</span></div><button class="switch ${on ? "on" : ""}" data-action="toggle-switch"></button></div>`)
              .join("")}
          </div>
        </div>
      </div>
      <div class="card form-card">
        <div class="form-section"><h3>Данные компании</h3><p>Используются в отчётах и кассовых документах</p><div class="form-grid">
          <div class="field"><label>Название</label><input value="BAY Parfume" /></div>
          <div class="field"><label>БИН</label><input value="240640012345" /></div>
          <div class="field full"><label>Адрес бутика</label><input value="г. Алматы, пр. Достык, 87" /></div>
          <div class="field"><label>Телефон</label><input value="+7 727 354 08 08" /></div>
          <div class="field"><label>Email</label><input value="office@bayparfume.kz" /></div>
        </div></div>
        <div class="form-section"><h3>Правила склада</h3><p>Автоматические действия и пороговые значения</p><div class="form-grid">
          <div class="field"><label>Низкий остаток, шт.</label><input type="number" value="3" /></div>
          <div class="field"><label>Валюта</label><select><option>Казахстанский тенге (₸)</option></select></div>
        </div></div>
      </div>
    </div>`;
}

function renderProfile() {
  return `
    <div class="page-head"><div><h1 class="page-title">Личный кабинет</h1><p class="page-subtitle">Ваши данные, безопасность и персональные уведомления.</p></div></div>
    <div class="profile-layout">
      <aside class="card profile-card">
        <div class="profile-avatar">АН</div><h2>Айгерим Нурланова</h2><p>@aigerim.n</p><span class="profile-role">${state.role}</span>
        <div class="profile-meta">
          <div class="profile-meta-row">${icon("phone", 14)} +7 701 245 18 04</div>
          <div class="profile-meta-row">${icon("mail", 14)} aigerim@bayparfume.kz</div>
          <div class="profile-meta-row">${icon("telegram", 14)} Telegram подключён</div>
          <div class="profile-meta-row">${icon("clock", 14)} В системе с 12.02.2026</div>
        </div>
        <button class="btn btn-danger" style="width:100%;margin-top:12px" data-action="logout">${icon("logout", 14)} Выйти из системы</button>
      </aside>
      <section class="card form-card">
        <div class="form-section"><h3>Личные данные</h3><p>Основная информация профиля</p><div class="form-grid">
          <div class="field"><label>Имя</label><input value="Айгерим" /></div><div class="field"><label>Фамилия</label><input value="Нурланова" /></div>
          <div class="field"><label>Телефон</label><input value="+7 701 245 18 04" /></div><div class="field"><label>Email</label><input value="aigerim@bayparfume.kz" /></div>
        </div><div style="display:flex;justify-content:flex-end;margin-top:14px"><button class="btn btn-primary" data-action="save-profile">Сохранить изменения</button></div></div>
        <div class="form-section"><h3>Безопасность</h3><p>Управление паролем и активными сессиями</p>
          <div class="setting-row"><span class="quick-icon">${icon("lock", 17)}</span><div class="setting-copy"><strong>Пароль</strong><span>Последнее изменение 16 мая 2026</span></div><button class="btn btn-secondary btn-sm" data-action="change-password">Изменить</button></div>
          <div class="setting-row" style="margin-top:9px"><span class="quick-icon">${icon("telegram", 17)}</span><div class="setting-copy"><strong>Уведомления в Telegram</strong><span>Подключены для важных событий</span></div><button class="switch on" data-action="toggle-switch"></button></div>
        </div>
      </section>
    </div>`;
}

function renderNotifications() {
  return `<div class="notifications-panel">
    <div class="notifications-head"><strong>Уведомления</strong><button class="btn btn-ghost btn-sm" data-action="read-all">Прочитать все</button></div>
    ${[
      ["users", "Новая заявка на регистрацию", "Данияр Сулейменов · 3 мин", true],
      ["alert", "Низкий остаток", "Santal 33 · осталось 2 шт.", true],
      ["expense", "Добавлен новый расход", "23 500 ₸ · Мади С.", false],
      ["cash", "Касса открыта", "Смена №0428 · сегодня, 09:04", false],
    ]
      .map(([ico, t, s, unread]) => `<div class="notification-item ${unread ? "unread" : ""}"><div class="activity-icon">${icon(ico, 14)}</div><div class="activity-copy"><strong>${t}</strong><span>${s}</span></div></div>`)
      .join("")}
  </div>`;
}

function showModal(content, size = "") {
  document.getElementById("modal-root").innerHTML = `<div class="modal-backdrop" data-action="close-modal"><div class="modal ${size}" role="dialog" aria-modal="true" onclick="event.stopPropagation()">${content}</div></div>`;
}

function closeModal() {
  document.getElementById("modal-root").innerHTML = "";
}

function showProductDetail(id) {
  const p = products.find((item) => item.id === id);
  if (!p) return;
  showModal(`
    <div class="modal-head"><div><h2>Карточка парфюма</h2><p>${p.sku}</p></div><button class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
    <div class="modal-body"><div class="product-detail">
      <div class="detail-visual" style="--visual-bg:${p.bg}"><div class="bottle" style="--bottle-color:${p.bottle};--cap-color:${p.cap}"></div></div>
      <div class="detail-info"><div class="product-brand">${p.brand}</div><h3>${p.name}</h3><span class="status ${p.stock <= 3 ? "danger" : ""}">${p.stock <= 3 ? "Низкий остаток" : "В наличии"}</span><p>${p.notes}. Оригинальная парфюмерная вода в фирменной упаковке.</p>
        <div class="detail-grid"><div class="detail-cell"><span>Объём</span><strong>${p.volume}</strong></div><div class="detail-cell"><span>Категория</span><strong>${p.category}</strong></div><div class="detail-cell"><span>Остаток</span><strong>${p.stock} шт.</strong></div><div class="detail-cell"><span>Цена</span><strong>${money(p.price)}</strong></div></div>
      </div>
    </div></div>
    <div class="modal-foot">${state.role === "ADMIN" ? `<button class="btn btn-secondary" data-action="edit-product">${icon("edit", 14)} Редактировать</button>` : ""}<button class="btn btn-primary" data-action="modal-add-to-cart" data-id="${p.id}">${icon("cart", 14)} Добавить в чек</button></div>
  `);
}

function showProductForm() {
  showModal(`
    <form id="product-form">
      <div class="modal-head"><div><h2>Новый парфюм</h2><p>Создание карточки товара на складе</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body"><div class="form-grid">
        <div class="field"><label>Бренд</label><input name="brand" required placeholder="Например, Byredo" /></div>
        <div class="field"><label>Название</label><input name="name" required placeholder="Название аромата" /></div>
        <div class="field"><label>Объём</label><input name="volume" required placeholder="100 мл" /></div>
        <div class="field"><label>Категория</label><select name="category"><option>Унисекс</option><option>Женский</option><option>Мужской</option></select></div>
        <div class="field"><label>Закупочная цена</label><input name="cost" type="number" required placeholder="0" /></div>
        <div class="field"><label>Цена продажи</label><input name="price" type="number" required placeholder="0" /></div>
        <div class="field"><label>Начальный остаток</label><input name="stock" type="number" required value="1" min="0" /></div>
        <div class="field"><label>SKU</label><input name="sku" required placeholder="BRAND-NAME-100" /></div>
        <div class="field full"><label>Ноты и описание</label><textarea name="notes" placeholder="Верхние ноты, сердце, база…"></textarea></div>
      </div></div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("plus", 14)} Добавить на склад</button></div>
    </form>`);
}

function showExpenseForm() {
  showModal(`
    <form id="expense-form">
      <div class="modal-head"><div><h2>Новый расход</h2><p>Операция будет записана в журнал действий</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body"><div class="form-grid">
        <div class="field"><label>Категория</label><select name="category"><option>Закупка</option><option>Упаковка</option><option>Доставка</option><option>Аренда</option><option>Маркетинг</option><option>Другое</option></select></div>
        <div class="field"><label>Сумма</label><input name="amount" type="number" required placeholder="0" /></div>
        <div class="field full"><label>Комментарий</label><textarea name="comment" required placeholder="За что произведена оплата?"></textarea></div>
      </div></div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} Сохранить расход</button></div>
    </form>`, "sm");
}

function showShiftModal() {
  const isOpen = state.shiftOpen;
  showModal(`
    <div class="modal-head"><div><h2>${isOpen ? "Закрытие кассы" : "Открытие кассы"}</h2><p>${isOpen ? "Смена №0428 · открыта в 09:04" : "Начало новой кассовой смены"}</p></div><button class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
    <div class="modal-body">
      ${
        isOpen
          ? `<div class="stats-grid" style="grid-template-columns:repeat(2,1fr);margin:0"><div class="worker-stat"><span>Продаж</span><strong>18 чеков</strong></div><div class="worker-stat"><span>Выручка</span><strong>1 284 000 ₸</strong></div><div class="worker-stat"><span>Наличные</span><strong>352 000 ₸</strong></div><div class="worker-stat"><span>Карта</span><strong>932 000 ₸</strong></div></div><div class="field" style="margin-top:16px"><label>Фактически в кассе</label><input id="cash-close-amount" type="number" value="477000" /></div>`
          : `<div class="field"><label>Начальный остаток в кассе</label><input id="cash-open-amount" type="number" value="125000" /></div>`
      }
    </div>
    <div class="modal-foot"><button class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn ${isOpen ? "btn-danger" : "btn-primary"}" data-action="confirm-shift">${icon(isOpen ? "lock" : "unlock", 14)} ${isOpen ? "Закрыть смену" : "Открыть смену"}</button></div>
  `, "sm");
}

function showToast(title, text = "Изменения сохранены") {
  const root = document.getElementById("toast-root");
  if (!root.querySelector(".toast-stack")) root.innerHTML = '<div class="toast-stack"></div>';
  const toast = document.createElement("div");
  toast.className = "toast";
  toast.innerHTML = `<div class="toast-icon">${icon("check", 16)}</div><div class="toast-copy"><strong>${title}</strong><span>${text}</span></div><button class="toast-close">${icon("x", 13)}</button>`;
  root.querySelector(".toast-stack").appendChild(toast);
  toast.querySelector(".toast-close").addEventListener("click", () => toast.remove());
  setTimeout(() => {
    toast.style.opacity = "0";
    toast.style.transform = "translateY(8px)";
    setTimeout(() => toast.remove(), 220);
  }, 3500);
}

function addToCart(id) {
  if (!state.shiftOpen) {
    showToast("Касса закрыта", "Откройте кассовую смену перед продажей");
    return;
  }
  const product = products.find((p) => p.id === id);
  if (!product || product.stock <= 0) return;
  const existing = state.cart.find((item) => item.id === id);
  if (existing) {
    if (existing.qty < product.stock) existing.qty += 1;
  } else {
    state.cart.push({ ...product, qty: 1 });
  }
  render();
}

document.addEventListener("click", (event) => {
  const pageButton = event.target.closest("[data-page]");
  if (pageButton) {
    state.page = pageButton.dataset.page;
    state.sidebarOpen = false;
    state.notificationsOpen = false;
    window.scrollTo({ top: 0, behavior: "smooth" });
    render();
    return;
  }

  const paymentButton = event.target.closest("[data-payment]");
  if (paymentButton) {
    state.payment = paymentButton.dataset.payment;
    render();
    return;
  }

  const filterButton = event.target.closest("[data-inventory-filter]");
  if (filterButton) {
    state.inventoryFilter = filterButton.dataset.inventoryFilter;
    render();
    return;
  }

  const viewButton = event.target.closest("[data-view]");
  if (viewButton) {
    state.inventoryView = viewButton.dataset.view;
    render();
    return;
  }

  const actionEl = event.target.closest("[data-action]");
  if (!actionEl) {
    if (state.notificationsOpen && !event.target.closest(".notifications-panel")) {
      state.notificationsOpen = false;
      render();
    }
    return;
  }

  const action = actionEl.dataset.action;
  const id = Number(actionEl.dataset.id);

  switch (action) {
    case "toggle-sidebar":
      state.sidebarOpen = !state.sidebarOpen;
      render();
      break;
    case "close-sidebar":
      state.sidebarOpen = false;
      render();
      break;
    case "toggle-role":
      state.role = state.role === "ADMIN" ? "TRADER" : "ADMIN";
      if (state.role === "TRADER" && ["admin", "reports", "workers", "expenses", "log", "settings"].includes(state.page)) state.page = "cash";
      render();
      showToast(`Режим ${state.role}`, state.role === "ADMIN" ? "Доступны административные разделы" : "Показан интерфейс продавца");
      break;
    case "notifications":
      state.notificationsOpen = !state.notificationsOpen;
      render();
      break;
    case "read-all":
      state.notificationsOpen = false;
      render();
      showToast("Уведомления прочитаны");
      break;
    case "help":
      showToast("Центр помощи", "В демо-версии все действия безопасны");
      break;
    case "add-to-cart":
    case "modal-add-to-cart":
      closeModal();
      addToCart(id);
      break;
    case "increase-qty": {
      const item = state.cart.find((x) => x.id === id);
      const product = products.find((x) => x.id === id);
      if (item && item.qty < product.stock) item.qty += 1;
      render();
      break;
    }
    case "decrease-qty": {
      const item = state.cart.find((x) => x.id === id);
      if (item && item.qty > 1) item.qty -= 1;
      else state.cart = state.cart.filter((x) => x.id !== id);
      render();
      break;
    }
    case "checkout": {
      if (!state.cart.length) break;
      const total = state.cart.reduce((sum, item) => sum + item.price * item.qty, 0);
      state.cart.forEach((item) => {
        const product = products.find((p) => p.id === item.id);
        product.stock -= item.qty;
      });
      state.cart = [];
      render();
      showToast("Продажа проведена", `${money(total)} · остатки обновлены`);
      break;
    }
    case "toggle-shift":
      showShiftModal();
      break;
    case "confirm-shift":
      state.shiftOpen = !state.shiftOpen;
      closeModal();
      render();
      showToast(state.shiftOpen ? "Касса открыта" : "Касса закрыта", state.shiftOpen ? "Можно начинать продажи" : "Отчёт отправлен ADMIN в Telegram");
      break;
    case "shift-report":
      state.page = "reports";
      render();
      break;
    case "product-detail":
      showProductDetail(id);
      break;
    case "add-product":
    case "edit-product":
      showProductForm();
      break;
    case "add-expense":
      showExpenseForm();
      break;
    case "approve-user":
    case "reject-user": {
      const user = state.requests.find((r) => r.id === id);
      state.requests = state.requests.filter((r) => r.id !== id);
      render();
      showToast(action === "approve-user" ? "Пользователь подтверждён" : "Заявка отклонена", `${user?.name || "Пользователь"} получит уведомление в Telegram`);
      break;
    }
    case "toggle-worker":
      showToast("Статус изменён", "Пользователь получит уведомление в Telegram");
      break;
    case "toggle-switch":
      actionEl.classList.toggle("on");
      break;
    case "export":
      showToast("Экспорт подготовлен", "Файл будет доступен в разделе загрузок");
      break;
    case "invite":
      showToast("Ссылка создана", "Приглашение можно отправить в Telegram");
      break;
    case "save-settings":
    case "save-profile":
      showToast("Изменения сохранены");
      break;
    case "change-password":
      showToast("Ссылка отправлена", "Проверьте сообщения от Telegram Bot");
      break;
    case "logout":
      showToast("Демо-режим", "Выход отключён в интерактивном прототипе");
      break;
    case "close-modal":
      closeModal();
      break;
  }
});

document.addEventListener("input", (event) => {
  if (event.target.id === "product-search") {
    const cursor = event.target.selectionStart;
    state.productQuery = event.target.value;
    render();
    const input = document.getElementById("product-search");
    input.focus();
    input.setSelectionRange(cursor, cursor);
  }
  if (event.target.id === "inventory-search") {
    const cursor = event.target.selectionStart;
    state.inventoryQuery = event.target.value;
    render();
    const input = document.getElementById("inventory-search");
    input.focus();
    input.setSelectionRange(cursor, cursor);
  }
});

document.addEventListener("submit", (event) => {
  event.preventDefault();
  if (event.target.id === "product-form") {
    const data = new FormData(event.target);
    const palette = [
      ["#e5ddd5", "#b68b70", "#3c3430"],
      ["#e8dadd", "#925361", "#514245"],
      ["#dde7e1", "#73917e", "#343b36"],
    ][products.length % 3];
    products.push({
      id: Date.now(),
      brand: data.get("brand"),
      name: data.get("name"),
      volume: data.get("volume"),
      category: data.get("category"),
      cost: Number(data.get("cost")),
      price: Number(data.get("price")),
      stock: Number(data.get("stock")),
      sku: data.get("sku"),
      notes: data.get("notes") || "Парфюмерная композиция",
      bg: palette[0],
      bottle: palette[1],
      cap: palette[2],
    });
    closeModal();
    render();
    showToast("Парфюм добавлен", "Карточка появилась на складе");
  }
  if (event.target.id === "expense-form") {
    const data = new FormData(event.target);
    state.expenses.unshift({
      id: Date.now(),
      category: data.get("category"),
      comment: data.get("comment"),
      amount: Number(data.get("amount")),
      author: "Айгерим Н.",
      date: "25 июн, 15:46",
    });
    closeModal();
    render();
    showToast("Расход добавлен", "ADMIN получили уведомление в Telegram");
  }
});

render();
