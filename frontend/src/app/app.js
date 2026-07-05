import { apiClient, authStorage } from '../api/apiClient.js';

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
  refreshCw: '<path d="M21 12a9 9 0 0 1-15.5 6.3L3 16"/><path d="M3 16v5h5"/><path d="M3 12a9 9 0 0 1 15.5-6.3L21 8"/><path d="M21 8V3h-5"/>',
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


const palette = [
  ["#e5ddd5", "#b68b70", "#3c3430"],
  ["#e3e6dc", "#6f765c", "#424735"],
  ["#dde7e1", "#73917e", "#343b36"],
  ["#e6e0d5", "#8b7b5c", "#57513f"],
  ["#e9e3d7", "#d5c9aa", "#302c28"],
];

const state = {
  page: "cash",
  sidebarOpen: false,
  notificationsOpen: false,
  loading: false,
  bootstrapped: false,
  error: "",
  user: authStorage.getUser(),
  token: authStorage.getToken(),
  currentShift: null,
  cart: [],
  payment: "CARD",
  productQuery: "",
  inventoryQuery: "",
  inventoryFilter: "all",
  inventoryView: "grid",
  perfumes: [],
  requests: [],
  registrationFilter: "PENDING",
  expenses: [],
  workers: [],
  auditLog: [],
  sales: [],
  report: null,
  reportDate: new Date().toISOString().slice(0, 10),
  shiftReport: null,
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

const adminPages = ["admin", "reports", "workers", "expenses", "log", "settings"];

function money(value) {
  return new Intl.NumberFormat("ru-RU").format(Number(value || 0)) + " ⃀";
}

function moneyOrDash(value) {
  return value === null || value === undefined ? "—" : money(value);
}

function stockMl(value) {
  return `${new Intl.NumberFormat("ru-RU").format(Number(value || 0))} мл`;
}

function stockTagText(p) {
  if (Number(p.stock || 0) <= 0) return "Закончился";
  if (p.stock <= p.minStock) return `Мало · ${stockMl(p.stock)}`;
  return stockMl(p.stock);
}

function stockTagClass(p) {
  if (Number(p.stock || 0) <= 0) return "empty";
  return p.stock <= p.minStock ? "low" : "";
}

function shiftDisplay(shift) {
  if (!shift) return "Смена";
  return `Смена №${shift.dailyShiftNumber || shift.id}`;
}

function renderSearchInput(id, value, placeholder) {
  return `${icon("search", 16)}<input id="${id}" value="${escapeHtml(value)}" placeholder="${placeholder}" autocomplete="off" inputmode="search" />`;
}

function renderPreservingInput(inputId, selectionStart, selectionEnd) {
  render();
  requestAnimationFrame(() => {
    const input = document.getElementById(inputId);
    if (!input) return;
    input.focus({ preventScroll: true });
    const start = selectionStart ?? input.value.length;
    const end = selectionEnd ?? start;
    try {
      input.setSelectionRange(start, end);
    } catch {
      // Mobile browsers can refuse selection on some input modes. Focus is still preserved.
    }
  });
}

function clampVolumeMl(value, min, max) {
  const parsed = Number.parseInt(value, 10);
  const safeMax = Math.max(min, Number(max || 0));
  if (!Number.isFinite(parsed)) return min;
  return Math.min(Math.max(parsed, min), safeMax);
}

function itemMaxVolume(item) {
  return Math.min(Number(item.stock || 0), Number(item.maxSaleVolumeMl || 5000), 5000);
}

function formatDateTime(value) {
  if (!value) return "—";
  try {
    return new Intl.DateTimeFormat("ru-RU", {
      day: "2-digit",
      month: "short",
      hour: "2-digit",
      minute: "2-digit"
    }).format(new Date(value));
  } catch {
    return "—";
  }
}

function formatDate(value) {
  if (!value) return new Date().toISOString().slice(0, 10);
  return value instanceof Date ? value.toISOString().slice(0, 10) : value;
}

function initials(name = "") {
  return name
    .split(" ")
    .filter(Boolean)
    .map((part) => part[0])
    .slice(0, 2)
    .join("") || "BP";
}

function escapeHtml(value = "") {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

function roleTitle(role) {
  return role === "ADMIN" ? "Администратор" : "Продавец";
}

function statusTitle(status) {
  const labels = {
    ACTIVE: "Активен",
    ARCHIVED: "В архиве",
    DISABLED: "Отключён",
    PENDING_PASSWORD: "Ожидает пароль",
    OPEN: "Открыта",
    CLOSED: "Закрыта",
    PENDING: "Ожидает",
    APPROVED: "Подтверждена",
    REJECTED: "Отклонена"
  };
  return labels[status] || status || "—";
}

function mapPerfume(p) {
  const colors = palette[Number(p.id || 0) % palette.length];
  return {
    id: p.id,
    brand: p.brand,
    name: p.name,
    volumeMl: p.volumeMl,
    price: Number(p.salePrice || 0),
    cost: Number(p.purchasePrice || 0),
    stock: Number(p.stockQuantity || 0),
    minStock: Number(p.minStockQuantity || 0),
    maxSaleVolumeMl: Number(p.maxSaleVolumeMl || 5000),
    sku: p.sku,
    status: p.status,
    category: p.status === "ARCHIVED" ? "Архив" : "Склад",
    notes: "Карточка парфюма",
    bg: colors[0],
    bottle: colors[1],
    cap: colors[2]
  };
}

function normalizePayment(value) {
  const allowed = ["CASH", "CARD", "TRANSFER", "MIXED"];
  return allowed.includes(value) ? value : "CARD";
}

function isAuthenticated() {
  return Boolean(state.token && state.user);
}

function isAdmin() {
  return state.user?.role === "ADMIN";
}

function errorTitle(error) {
  if (!error?.status) return "Ошибка";
  if (error.status === 400) return "Проверьте данные";
  if (error.status === 401) return "Нужно войти заново";
  if (error.status === 403) return "Нет доступа";
  if (error.status === 404) return "Не найдено";
  if (error.status === 409) return "Действие невозможно";
  if (error.status === 429) return "Слишком много запросов";
  if (error.status >= 500) return "Ошибка сервера";
  return "Ошибка";
}

function userMessage(error, fallback = "Операция не выполнена") {
  return error?.message || fallback;
}

function authMode() {
  const params = new URLSearchParams(window.location.search);
  if (window.location.pathname.includes("password") || params.has("token")) {
    return "password";
  }
  return "login";
}

async function run(action, successMessage, options = {}) {
  state.loading = true;
  if (!options.keepError) state.error = "";
  render();
  try {
    const result = await action();
    if (successMessage) showToast(successMessage);
    return result;
  } catch (error) {
    const message = userMessage(error);
    if (!options.toastOnly) state.error = message;
    showToast(errorTitle(error), message);
    if (error.status === 401) {
      logout(false);
    }
    return null;
  } finally {
    state.loading = false;
    render();
  }
}

async function loadWorkspace(options = {}) {
  if (!isAuthenticated()) {
    state.bootstrapped = true;
    render();
    return;
  }

  state.loading = true;
  render();

  const manual = Boolean(options.manual || options.throwOnError);
  const optionalErrors = [];

  try {
    const currentUser = await apiClient.get("/auth/me");
    if (currentUser) {
      state.user = currentUser;
      authStorage.save({
        accessToken: state.token,
        refreshToken: authStorage.getRefreshToken(),
        userId: currentUser.id,
        fullName: currentUser.fullName,
        role: currentUser.role
      });
    }

    const perfumes = await apiClient.get("/perfumes");
    state.perfumes = (perfumes || []).map(mapPerfume);

    state.currentShift = await apiClient.get("/cash-shifts/current").catch((error) => {
      optionalErrors.push(error);
      return null;
    });

    state.sales = await apiClient.get("/sales").catch((error) => {
      optionalErrors.push(error);
      return [];
    });

    if (isAdmin()) {
      await loadAdminData(false).catch((error) => {
        optionalErrors.push(error);
      });
    } else {
      state.expenses = [];
      state.requests = [];
      state.workers = [];
      state.auditLog = [];
    }

    await loadReport(false).catch((error) => {
      optionalErrors.push(error);
    });

    state.error = "";
    if (manual && optionalErrors.length) {
      showToast("Данные обновлены частично", userMessage(optionalErrors[0], "Некоторые данные сейчас недоступны"));
    }
  } catch (error) {
    state.error = userMessage(error, "Не удалось загрузить данные");
    if (error.status === 401) {
      logout(false);
    }
    if (options.throwOnError) {
      throw error;
    }
  } finally {
    state.loading = false;
    state.bootstrapped = true;
    render();
  }
}

async function loadAdminData(shouldRender = true) {
  if (!isAdmin()) return;
  const registrationQuery = state.registrationFilter === "ALL" ? "" : `?status=${state.registrationFilter}`;
  const [requests, workers, auditLog] = await Promise.all([
    apiClient.get(`/admin/registrations${registrationQuery}`),
    apiClient.get("/admin/workers"),
    apiClient.get("/audit-log"),
  ]);
  state.requests = requests || [];
  state.workers = workers || [];
  state.auditLog = auditLog || [];
  if (shouldRender) render();
}

async function loadReport(shouldRender = true) {
  if (!isAdmin()) return;
  const date = state.reportDate || formatDate(new Date());
  state.report = await apiClient.get(`/reports/daily?date=${date}`);
  state.shiftReport = state.currentShift?.id
    ? await apiClient.get(`/reports/cash-shifts/${state.currentShift.id}`).catch(() => null)
    : null;
  if (shouldRender) render();
}

function logout(show = true) {
  const refreshToken = authStorage.getRefreshToken();
  if (refreshToken) {
    apiClient.post("/auth/logout", { refreshToken }).catch(() => {});
  }
  authStorage.clear();
  state.token = null;
  state.user = null;
  state.cart = [];
  state.currentShift = null;
  state.page = "cash";
  if (show) showToast("Выход выполнен", "Сессия очищена");
  render();
}

function render() {
  const app = document.getElementById("app");

  if (!isAuthenticated()) {
    app.innerHTML = renderAuthShell();
    return;
  }


  app.innerHTML = `
    <div class="app-shell">
      ${state.sidebarOpen ? '<div class="sidebar-scrim" data-action="close-sidebar"></div>' : ""}
      ${renderSidebar()}
      <main class="main">
        ${renderTopbar()}
        <div class="content">
          ${state.error ? `<div class="feedback feedback-error">${icon("alert", 16)} ${escapeHtml(state.error)}</div>` : ""}
          ${state.loading ? `<div class="feedback feedback-info">${icon("clock", 16)} Загружаем данные…</div>` : ""}
          ${renderPage()}
        </div>
      </main>
      ${state.notificationsOpen ? renderNotifications() : ""}
    </div>
  `;
}

function renderAuthShell() {
  return `
    <main class="auth-shell">
      <section class="auth-card">
        <div class="brand auth-brand">
          <div class="brand-mark">BP</div>
          <div class="brand-copy"><strong>BAY Parfume</strong><span>operations</span></div>
        </div>
        ${authMode() === "password" ? renderPasswordSetup() : renderLogin()}
      </section>
    </main>
  `;
}

function renderLogin() {
  return `
    <div class="auth-copy">
      <h1>Вход в web-приложение</h1>
      <p>Введите email и пароль для входа в систему.</p>
    </div>
    <form id="login-form" class="auth-form">
      <label>Email<input class="input" name="email" type="email" autocomplete="email" required placeholder="admin@bay.kz"></label>
      <label>Пароль<input class="input" name="password" type="password" autocomplete="current-password" required minlength="8" placeholder="••••••••"></label>
      <button class="btn btn-primary" type="submit" ${state.loading ? "disabled" : ""}>${icon("unlock", 15)} Войти</button>
    </form>
  `;
}

function renderPasswordSetup() {
  const token = new URLSearchParams(window.location.search).get("token") || "";
  return `
    <div class="auth-copy">
      <h1>Создание пароля</h1>
      <p>Эта страница используется после подтверждения Telegram-заявки ADMIN в web-админке.</p>
    </div>
    <form id="password-setup-form" class="auth-form">
      <input type="hidden" name="token" value="${escapeHtml(token)}">
      <label>Новый пароль<input class="input" name="password" type="password" minlength="8" required placeholder="Минимум 8 символов"></label>
      <label>Повторите пароль<input class="input" name="passwordRepeat" type="password" minlength="8" required placeholder="Повтор пароля"></label>
      <button class="btn btn-primary" type="submit" ${state.loading ? "disabled" : ""}>${icon("check", 15)} Сохранить пароль</button>
    </form>
  `;
}

function renderSidebar() {
  const mainNav = [
    ["cash", "cash", "Касса"],
    ["warehouse", "warehouse", "Склад"],
    ...(isAdmin() ? [["admin", "admin", "Админка", state.requests.length]] : []),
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
      ${icon(ico, 18)}<span>${label}</span>${badge ? `<b class="nav-badge">${badge}</b>` : ""}
    </button>`;

  return `
    <aside class="sidebar ${state.sidebarOpen ? "open" : ""}">
      <div class="brand"><div class="brand-mark">BP</div><div class="brand-copy"><strong>BAY Parfume</strong><span>operations</span></div></div>
      <nav class="nav-wrap">
        <div class="nav-label">Рабочее пространство</div>
        ${mainNav.map(navItem).join("")}
        ${isAdmin() ? `<div class="nav-label">Управление</div>${adminNav.map(navItem).join("")}` : ""}
      </nav>
      <div class="sidebar-user">
        <div class="avatar">${initials(state.user?.fullName)}</div>
        <div class="sidebar-user-copy"><strong>${escapeHtml(state.user?.fullName || "Пользователь")}</strong><span>${roleTitle(state.user?.role)}</span></div>
        <button class="sidebar-role-toggle" data-action="logout" title="Выйти">${icon("logout", 14)}</button>
      </div>
    </aside>`;
}

function renderTopbar() {
  const [section, title] = pageMeta[state.page] || pageMeta.cash;
  const today = new Intl.DateTimeFormat("ru-RU", { day: "2-digit", month: "long", year: "numeric" }).format(new Date());
  return `
    <header class="topbar">
      <button class="icon-btn mobile-menu" data-action="toggle-sidebar" aria-label="Меню">${icon("menu")}</button>
      <div class="breadcrumb"><small>${section}</small><strong>${title}</strong></div>
      <div class="topbar-actions">
        <div class="date-chip">${icon("calendar", 14)} ${today}</div>
        <button class="icon-btn" data-action="refresh" aria-label="Обновить">${icon("refreshCw", 17)}</button>
        <button class="icon-btn" data-action="notifications" aria-label="Уведомления">${icon("bell", 17)}${state.requests.length ? '<span class="notification-dot"></span>' : ""}</button>
      </div>
    </header>`;
}

function renderPage() {
  switch (state.page) {
    case "warehouse": return renderWarehouse();
    case "admin": return isAdmin() ? renderAdmin() : renderForbidden("Админка доступна только ADMIN");
    case "reports": return isAdmin() ? renderReports() : renderForbidden("Отчёты доступны только ADMIN");
    case "workers": return isAdmin() ? renderWorkers() : renderForbidden("Работники доступны только ADMIN");
    case "expenses": return isAdmin() ? renderExpenses() : renderForbidden("Расходы доступны только ADMIN");
    case "log": return isAdmin() ? renderLog() : renderForbidden("Журнал действий доступен только ADMIN");
    case "settings": return isAdmin() ? renderSettings() : renderForbidden("Настройки доступны только ADMIN");
    case "profile": return renderProfile();
    default: return renderCash();
  }
}

function renderForbidden(message = "Недостаточно прав") {
  return `
    <section class="panel forbidden-panel">
      <div class="empty-state">
        <div class="empty-icon">${icon("lock", 28)}</div>
        <strong>403 · Доступ закрыт</strong>
        <p>${escapeHtml(message)}.</p>
        <button class="btn btn-primary" data-page="cash">${icon("cash", 14)} Вернуться в кассу</button>
      </div>
    </section>`;
}

function renderCash() {
  const filtered = state.perfumes.filter((p) =>
    `${p.brand} ${p.name} ${p.sku}`.toLowerCase().includes(state.productQuery.toLowerCase()) && p.status === "ACTIVE",
  );
  const shiftOpen = Boolean(state.currentShift?.id && state.currentShift.status === "OPEN");

  return `
    <div class="page-head">
      <div><h1 class="page-title">Новая продажа</h1><p class="page-subtitle">Сумма считается на сервере, остаток списывается в мл.</p></div>
      <div class="page-actions">
        ${isAdmin() ? `<button class="btn btn-secondary" data-page="reports">${icon("receipt", 15)} Отчёт дня</button>` : ""}
        <button class="btn ${shiftOpen ? "btn-danger" : "btn-primary"}" data-action="toggle-shift">${icon(shiftOpen ? "lock" : "unlock", 15)} ${shiftOpen ? "Закрыть кассу" : "Открыть кассу"}</button>
      </div>
    </div>
    <div class="shift-banner ${shiftOpen ? "" : "closed"}">
      <div class="shift-state-icon">${icon(shiftOpen ? "check" : "lock", 18)}</div>
      <div class="shift-copy"><strong>${shiftOpen ? "Кассовая смена открыта" : "Кассовая смена закрыта"}</strong><span>${shiftOpen ? `${shiftDisplay(state.currentShift)} · открыта ${formatDateTime(state.currentShift.openedAt)} · ${money(state.currentShift.openingCash)} на старте` : "Откройте смену, чтобы провести продажу"}</span></div>
      ${shiftOpen ? '<span class="status">Активна</span>' : '<span class="status neutral">Неактивна</span>'}
    </div>
    <div class="cash-layout">
      <section>
        <div class="catalog-toolbar"><div class="search-field">${renderSearchInput("product-search", state.productQuery, "Найти парфюм по названию, бренду или SKU…")}</div></div>
        <div class="product-grid">${filtered.map(renderProductCard).join("") || renderEmptySearch("Нет активных парфюмов", "Добавьте парфюмы в склад или проверьте фильтр поиска.")}</div>
      </section>
      ${renderCart(shiftOpen)}
    </div>`;
}

function renderProductCard(p) {
  const unavailable = Number(p.stock || 0) <= 0 || p.status !== "ACTIVE";
  return `
    <article class="product-card ${unavailable ? "product-card-unavailable" : ""}" data-action="add-to-cart" data-id="${p.id}" aria-disabled="${unavailable}">
      <div class="product-visual" style="--visual-bg:${p.bg}"><span class="stock-tag ${stockTagClass(p)}">${stockTagText(p)}</span><div class="bottle" style="--bottle-color:${p.bottle};--cap-color:${p.cap}"></div></div>
      <div class="product-info"><span class="product-brand">${escapeHtml(p.brand)}</span><strong class="product-name">${escapeHtml(p.name)}</strong><div class="product-meta"><span>${escapeHtml(p.sku)}</span></div><div class="product-price">${money(p.price)} / мл</div></div>
    </article>`;
}

function renderCart(shiftOpen) {
  const total = state.cart.reduce((sum, item) => sum + item.price * item.qty, 0);
  return `
    <aside class="cart-panel">
      <div class="cart-head"><div><h2>Чек продажи</h2><p>${state.cart.length ? `${state.cart.length} поз.` : "Пока пусто"}</p></div><span class="status ${shiftOpen ? "" : "neutral"}">${shiftOpen ? "готов" : "закрыто"}</span></div>
      <div class="cart-list">${state.cart.map(renderCartItem).join("") || renderEmptyCart()}</div>
      <div class="payment-grid">
        ${[["CASH", "banknote", "Наличные"], ["CARD", "card", "Карта"], ["TRANSFER", "split", "Перевод"], ["MIXED", "receipt", "Смешанная"]].map(([method, ico, label]) => `<button class="payment-option ${state.payment === method ? "active" : ""}" data-payment="${method}">${icon(ico, 16)}<span>${label}</span></button>`).join("")}
      </div>
      <div class="cart-summary"><div><span>Итого</span><strong>${money(total)}</strong></div><button class="btn btn-primary" data-action="checkout" ${!state.cart.length || !shiftOpen ? "disabled" : ""}>${icon("check", 15)} Провести продажу</button></div>
    </aside>`;
}

function renderCartItem(item) {
  return `
    <div class="cart-item">
      <div class="cart-thumb" style="--thumb-bg:${item.bg}"><div class="mini-bottle" style="--bottle-color:${item.bottle};--cap-color:${item.cap}"></div></div>
      <div class="cart-item-copy"><strong>${escapeHtml(item.name)}</strong><span>${escapeHtml(item.brand)} · ${money(item.price)} за 1 мл</span></div>
      <div class="qty-control"><button data-action="decrease-qty" data-id="${item.id}">−</button><input id="qty-${item.id}" class="qty-input" data-qty-input data-id="${item.id}" type="number" min="1" max="${itemMaxVolume(item)}" step="1" value="${item.qty}" aria-label="Объём продажи в мл"><span>мл</span><button data-action="increase-qty" data-id="${item.id}">+</button></div>
    </div>`;
}

function renderEmptyCart() {
  return `<div class="empty-cart"><div class="empty-cart-icon">${icon("cart", 30)}</div><strong>Чек пуст</strong><span>Выберите парфюм из каталога и добавьте объём в мл.</span></div>`;
}

function renderWarehouse() {
  const filtered = state.perfumes.filter((p) => {
    const matchQuery = `${p.brand} ${p.name} ${p.sku}`.toLowerCase().includes(state.inventoryQuery.toLowerCase());
    const matchFilter = state.inventoryFilter === "all" || (state.inventoryFilter === "low" && p.status === "ACTIVE" && p.stock <= p.minStock) || (state.inventoryFilter === "archived" && p.status === "ARCHIVED");
    return matchQuery && matchFilter;
  });
  const lowCount = state.perfumes.filter((p) => p.status === "ACTIVE" && p.stock <= p.minStock).length;

  return `
    <div class="page-head"><div><h1 class="page-title">Склад парфюмов</h1><p class="page-subtitle">Складской остаток ведётся в мл.</p></div>${isAdmin() ? `<div class="page-actions"><button class="btn btn-primary" data-action="add-product">${icon("plus", 15)} Добавить парфюм</button></div>` : ""}</div>
    <div class="inventory-controls">
      <div class="search-field">${renderSearchInput("inventory-search", state.inventoryQuery, "Поиск по складу…")}</div>
      <button class="filter-chip ${state.inventoryFilter === "all" ? "active" : ""}" data-inventory-filter="all">${icon("grid", 14)} Все <b>${state.perfumes.length}</b></button>
      <button class="filter-chip ${state.inventoryFilter === "low" ? "active warning" : "warning"}" data-inventory-filter="low">${icon("alert", 14)} Низкий остаток <b>${lowCount}</b></button>
      <button class="filter-chip ${state.inventoryFilter === "archived" ? "active muted" : "muted"}" data-inventory-filter="archived">${icon("lock", 14)} Архив</button>
      <div class="view-toggle"><button class="${state.inventoryView === "grid" ? "active" : ""}" data-view="grid">${icon("grid", 15)}</button><button class="${state.inventoryView === "list" ? "active" : ""}" data-view="list">${icon("list", 15)}</button></div>
    </div>
    ${state.inventoryView === "list" ? renderInventoryTable(filtered) : `<div class="inventory-grid">${filtered.map(renderInventoryCard).join("") || renderEmptySearch("Ничего не найдено", "Измените фильтр или добавьте парфюм.")}</div>`}`;
}

function renderInventoryCard(p) {
  return `
    <article class="inventory-card" data-action="product-detail" data-id="${p.id}">
      <div class="product-visual" style="--visual-bg:${p.bg}"><span class="stock-tag ${stockTagClass(p)}">${stockTagText(p)}</span><div class="bottle" style="--bottle-color:${p.bottle};--cap-color:${p.cap}"></div></div>
      <div class="inventory-card-body"><div class="inventory-card-top"><span class="product-brand brand-label">${escapeHtml(p.brand)}</span><span class="status inventory-status ${p.status === "ACTIVE" ? "active" : "archived"}">${statusTitle(p.status)}</span></div><h3>${escapeHtml(p.name)}</h3><div class="inventory-specs"><span>SKU</span><strong>${escapeHtml(p.sku)}</strong><span>Цена за 1 мл</span><strong>${money(p.price)}</strong><span>Мин. остаток</span><strong>${stockMl(p.minStock)}</strong><span>Макс. продажа</span><strong>${stockMl(p.maxSaleVolumeMl)}</strong></div></div>
    </article>`;
}

function renderInventoryTable(items) {
  return `<div class="inventory-table-wrap"><table><thead><tr><th>Парфюм</th><th>SKU</th><th>Остаток</th><th>Цена за 1 мл</th><th>Статус</th></tr></thead><tbody>${items.map((p) => `<tr data-action="product-detail" data-id="${p.id}"><td><div class="table-product"><div class="cart-thumb" style="--thumb-bg:${p.bg}"><div class="mini-bottle" style="--bottle-color:${p.bottle};--cap-color:${p.cap}"></div></div><div><strong>${escapeHtml(p.name)}</strong><span>${escapeHtml(p.brand)}</span></div></div></td><td>${escapeHtml(p.sku)}</td><td>${stockMl(p.stock)}</td><td>${money(p.price)}</td><td><span class="status inventory-status ${p.status === "ACTIVE" ? "active" : "archived"}">${statusTitle(p.status)}</span></td></tr>`).join("")}</tbody></table></div>`;
}

function renderAdmin() {
  const filters = [
    ["PENDING", "Ожидают"],
    ["APPROVED", "Подтверждённые"],
    ["REJECTED", "Отклонённые"],
    ["ALL", "Все"],
  ];
  return `
    <div class="page-head"><div><h1 class="page-title">Админ-панель</h1><p class="page-subtitle">Подтверждение Telegram-регистраций и быстрые действия ADMIN.</p></div><div class="page-actions"><button class="btn btn-secondary" data-action="refresh-admin">${icon("refreshCw", 15)} Обновить</button><button class="btn btn-primary" data-action="add-product">${icon("plus", 15)} Новый парфюм</button></div></div>
    <div class="dashboard-grid">
      ${metricCard("Заявки", state.requests.length, state.registrationFilter === "ALL" ? "все статусы" : state.registrationFilter, "telegram")}
      ${metricCard("Парфюмов на складе", state.perfumes.length, "карточек", "warehouse")}
      ${metricCard("Низкий остаток", state.perfumes.filter((p) => p.status === "ACTIVE" && p.stock <= p.minStock).length, "нужна проверка", "alert")}
      ${metricCard("Сотрудников", state.workers.length, "ADMIN/TRADER", "users")}
    </div>
    <section class="panel">
      <div class="panel-head"><h2>Заявки на регистрацию</h2><p>Здесь ADMIN подтверждает или отклоняет заявки пользователей.</p></div>
      <div class="filter-pills">${filters.map(([value, label]) => `<button class="filter-pill ${state.registrationFilter === value ? "active" : ""}" data-registration-filter="${value}">${label}</button>`).join("")}</div>
      <div class="request-list">${state.requests.map(renderRequest).join("") || renderEmptySearch("Нет заявок", "Для выбранного статуса заявок нет.")}</div>
    </section>`;
}

function metricCard(title, value, caption, ico) {
  return `<article class="metric-card"><span class="metric-icon">${icon(ico, 18)}</span><div><strong>${value}</strong><span>${title}</span><small>${caption}</small></div></article>`;
}

function renderRequest(r) {
  const pending = r.status === "PENDING";
  const meta = [
    escapeHtml(r.phone || "без телефона"),
    escapeHtml(r.email),
    escapeHtml(r.requestedRole),
    `создана ${formatDateTime(r.createdAt)}`,
    r.processedAt ? `обработана ${formatDateTime(r.processedAt)}` : null,
    r.adminComment ? `комментарий: ${escapeHtml(r.adminComment)}` : null,
  ].filter(Boolean).join(" · ");
  return `<div class="request-row">
    <div class="avatar">${initials(r.fullName)}</div>
    <div class="request-copy"><strong>${escapeHtml(r.fullName)}</strong><span>${meta}</span></div>
    <span class="status ${pending ? "" : "neutral"}">${statusTitle(r.status)}</span>
    <div class="request-actions">${pending ? `<button class="btn btn-secondary btn-sm" data-action="reject-user" data-id="${r.id}">${icon("x", 13)} Отклонить</button><button class="btn btn-primary btn-sm" data-action="approve-user" data-id="${r.id}">${icon("check", 13)} Подтвердить</button>` : `<button class="btn btn-secondary btn-sm" disabled>${icon("check", 13)} Обработана</button>`}</div>
  </div>`;
}

function renderReports() {
  const report = state.report;
  const shiftReport = state.shiftReport;
  return `
    <div class="page-head"><div><h1 class="page-title">Отчёт за день</h1><p class="page-subtitle">Отчёты считаются по продажам, расходам и кассовым сменам.</p></div><div class="page-actions"><input class="input report-date-input" id="report-date" type="date" value="${escapeHtml(state.reportDate || formatDate(new Date()))}"><button class="btn btn-secondary" data-action="refresh-report">${icon("refreshCw", 15)} Обновить</button></div></div>
    <div class="dashboard-grid">
      ${metricCard("Продаж", report?.salesCount ?? 0, "операций", "receipt")}
      ${metricCard("Выручка", money(report?.revenue), "за выбранную дату", "cash")}
      ${metricCard("Расходы", money(report?.expenses), "за выбранную дату", "expense")}
      ${metricCard("Прибыль", money(report?.profit), "выручка - себестоимость - расходы", "arrowUp")}
    </div>
    ${shiftReport ? `<section class="panel"><div class="panel-head"><h2>Отчёт текущей смены #${shiftReport.shiftId}</h2><p>Ожидаемая касса считается как стартовая сумма + наличные продажи - расходы за время смены.</p></div><div class="dashboard-grid compact-grid">${metricCard("Наличные продажи", money(shiftReport.cashSales), "только CASH", "banknote")}${metricCard("Ожидаемая касса", money(shiftReport.expectedCash), "старт + cash - расходы", "cash")}${metricCard("Факт закрытия", moneyOrDash(shiftReport.closingCash), "пока смена открыта — нет", "lock")}${metricCard("Расхождение", moneyOrDash(shiftReport.difference), "факт - ожидание", "alert")}</div></section>` : ""}
    <section class="panel"><div class="panel-head"><h2>Последние продажи</h2><p>Список берётся из /api/sales.</p></div>${renderSalesTable()}</section>`;
}

function renderSalesTable() {
  return `<div class="table-scroll"><table><thead><tr><th>ID</th><th>Смена</th><th>Метод</th><th>Сумма</th><th>Позиций</th><th>Дата</th><th></th></tr></thead><tbody>${state.sales.map((s) => `<tr><td>#${s.id}</td><td>${s.shiftDailyNumber ? `№${s.shiftDailyNumber}` : `#${s.shiftId}`}</td><td>${s.paymentMethod}</td><td>${money(s.totalAmount)}</td><td>${s.items?.length ?? "—"}</td><td>${formatDateTime(s.createdAt)}</td><td><button class="btn btn-secondary btn-sm" data-action="sale-detail" data-id="${s.id}">${icon("eye", 12)} Детали</button></td></tr>`).join("") || `<tr><td colspan="7">Продаж пока нет</td></tr>`}</tbody></table></div>`;
}

function renderWorkers() {
  return `
    <div class="page-head"><div><h1 class="page-title">Работники</h1><p class="page-subtitle">Статус сотрудников влияет на возможность входа в систему.</p></div></div>
    <div class="workers-grid">${state.workers.map(renderWorker).join("") || renderEmptySearch("Работников нет", "Создайте их через Telegram-регистрацию и подтверждение.")}</div>`;
}

function renderWorker(worker) {
  const active = worker.status === "ACTIVE";
  return `<article class="worker-card"><div class="worker-top"><div class="worker-avatar">${initials(worker.fullName)}</div><div class="worker-copy"><strong>${escapeHtml(worker.fullName)}</strong><span>${worker.role} · ${escapeHtml(worker.email)}</span></div><span class="status ${active ? "" : "neutral"}">${statusTitle(worker.status)}</span></div><div class="worker-stats"><div class="worker-stat"><span>Телефон</span><strong>${escapeHtml(worker.phone || "—")}</strong></div><div class="worker-stat"><span>Роль</span><strong>${worker.role}</strong></div></div><div style="display:flex;gap:7px;margin-top:13px;flex-wrap:wrap"><button class="btn btn-secondary btn-sm" data-action="change-worker-role" data-id="${worker.id}">${icon("users", 12)} Сменить роль</button><button class="btn ${active ? "btn-danger" : "btn-primary"} btn-sm" data-action="toggle-worker" data-id="${worker.id}" data-status="${active ? "DISABLED" : "ACTIVE"}">${icon(active ? "lock" : "unlock", 12)} ${active ? "Отключить" : "Включить"}</button></div></article>`;
}

function renderExpenses() {
  return `
    <div class="page-head"><div><h1 class="page-title">Расходы</h1><p class="page-subtitle">Расходы учитываются в дневном отчёте.</p></div><div class="page-actions"><button class="btn btn-primary" data-action="add-expense">${icon("plus", 15)} Добавить расход</button></div></div>
    <section class="panel"><div class="table-scroll"><table><thead><tr><th>Название</th><th>Категория</th><th>Сумма</th><th>Комментарий</th><th>Дата</th></tr></thead><tbody>${state.expenses.map((e) => `<tr><td>${escapeHtml(e.title)}</td><td>${escapeHtml(e.category)}</td><td>${money(e.amount)}</td><td>${escapeHtml(e.comment || "—")}</td><td>${formatDateTime(e.createdAt)}</td></tr>`).join("") || `<tr><td colspan="5">Расходов пока нет</td></tr>`}</tbody></table></div></section>`;
}

function renderLog() {
  return `
    <div class="page-head"><div><h1 class="page-title">Журнал действий</h1><p class="page-subtitle">Здесь видны важные действия пользователей в системе.</p></div><div class="page-actions"><button class="btn btn-secondary" data-action="refresh-admin">${icon("refreshCw", 15)} Обновить</button></div></div>
    <section class="panel"><div class="table-scroll"><table><thead><tr><th>Дата</th><th>Пользователь</th><th>Действие</th><th>Сущность</th><th>Детали</th></tr></thead><tbody>${state.auditLog.map((l) => `<tr><td>${formatDateTime(l.createdAt)}</td><td>${l.actorUserId || "system"}</td><td>${escapeHtml(l.action)}</td><td>${escapeHtml(l.entityType || "—")} ${l.entityId ? `#${l.entityId}` : ""}</td><td>${escapeHtml(l.details || "—")}</td></tr>`).join("") || `<tr><td colspan="5">Действий пока нет</td></tr>`}</tbody></table></div></section>`;
}

function renderSettings() {
  return `
    <div class="page-head"><div><h1 class="page-title">Настройки</h1><p class="page-subtitle">Секреты не должны попадать в репозиторий. Используйте .env.example как шаблон.</p></div></div>
    <section class="panel"><div class="setting-row"><div class="setting-copy"><strong>Telegram Bot</strong><span>Уведомления отправляются через Telegram при важных событиях.</span></div><span class="status">active</span></div><div class="setting-row"><div class="setting-copy"><strong>JWT</strong><span>Access token хранится в localStorage и передаётся в Authorization Bearer.</span></div><span class="status">active</span></div></section>`;
}

function renderProfile() {
  return `<div class="page-head"><div><h1 class="page-title">Личный кабинет</h1><p class="page-subtitle">Данные текущей сессии.</p></div></div><section class="panel profile-panel"><div class="profile-hero"><div class="avatar xl">${initials(state.user?.fullName)}</div><div><h2>${escapeHtml(state.user?.fullName || "Пользователь")}</h2><p>${roleTitle(state.user?.role)}</p></div></div><button class="btn btn-danger" data-action="logout">${icon("logout", 14)} Выйти из системы</button></section>`;
}

function renderNotifications() {
  return `<aside class="notifications-panel"><div class="notifications-head"><strong>Уведомления</strong><button class="btn btn-ghost btn-sm" data-action="read-all">Закрыть</button></div>${state.requests.length ? state.requests.slice(0, 5).map((r) => `<div class="notification-item"><span>${icon("telegram", 16)}</span><div><strong>Новая заявка</strong><p>${escapeHtml(r.fullName)} · ${r.requestedRole}</p></div></div>`).join("") : `<div class="notification-item"><span>${icon("check", 16)}</span><div><strong>Нет новых уведомлений</strong><p>Активных заявок сейчас нет.</p></div></div>`}</aside>`;
}

function renderEmptySearch(title = "Ничего не найдено", text = "Попробуйте изменить запрос.") {
  return `<div class="empty-state"><div class="empty-icon">${icon("search", 28)}</div><strong>${title}</strong><p>${text}</p></div>`;
}

function showModal(content, size = "") {
  document.getElementById("modal-root").innerHTML = `<div class="modal-backdrop"><div class="modal ${size}" role="dialog" aria-modal="true">${content}</div></div>`;
}

function closeModal() {
  document.getElementById("modal-root").innerHTML = "";
}


async function showSaleDetail(id) {
  showModal(`
    <div class="modal-head"><div><h2>Детали продажи</h2><p>Загружаем чек #${id}.</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
    <div class="modal-body"><div class="feedback feedback-info">${icon("clock", 16)} Загрузка продажи…</div></div>
  `, "lg");

  try {
    const sale = await apiClient.get(`/sales/${id}`);
    const rows = (sale.items || []).map((item) => `
      <tr>
        <td><strong>${escapeHtml(item.name || "Парфюм")}</strong><br><span>${escapeHtml(item.brand || "—")} · ${escapeHtml(item.sku || "SKU не найден")}</span></td>
        <td>${stockMl(item.quantity)}</td>
        <td>${money(item.unitPrice)}</td>
        <td>${money(item.lineTotal)}</td>
      </tr>`).join("");

    showModal(`
      <div class="modal-head"><div><h2>Продажа #${sale.id}</h2><p>${sale.shiftDailyNumber ? `Смена №${sale.shiftDailyNumber}` : `Смена #${sale.shiftId}`} · ${sale.paymentMethod} · ${formatDateTime(sale.createdAt)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body">
        <div class="dashboard-grid compact-grid">
          ${metricCard("Итого", money(sale.totalAmount), "сумма продажи", "cash")}
          ${metricCard("Позиций", sale.items?.length || 0, "строк в чеке", "receipt")}
          ${metricCard("Продавец", sale.traderFullName || `#${sale.traderId}`, "ответственный", "user")}
        </div>
        <div class="table-scroll sale-detail-table"><table><thead><tr><th>Парфюм</th><th>Продано</th><th>Цена за 1 мл</th><th>Сумма</th></tr></thead><tbody>${rows || `<tr><td colspan="4">Позиции продажи не найдены</td></tr>`}</tbody></table></div>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Закрыть</button></div>
    `, "lg");
  } catch (error) {
    showToast("Не удалось загрузить продажу", error.message || "Не удалось выполнить запрос");
    closeModal();
  }
}

function showProductDetail(id) {
  const p = state.perfumes.find((item) => item.id === id);
  if (!p) return;
  showModal(`
    <div class="modal-head"><div><h2>Карточка парфюма</h2><p>${escapeHtml(p.sku)}</p></div><button class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
    <div class="modal-body product-detail"><div class="product-visual" style="--visual-bg:${p.bg}"><div class="bottle" style="--bottle-color:${p.bottle};--cap-color:${p.cap}"></div></div><div class="detail-info"><span class="product-brand">${escapeHtml(p.brand)}</span><h3>${escapeHtml(p.name)}</h3><p>${escapeHtml(p.notes)}</p><div class="inventory-specs"><span>Цена за 1 мл</span><strong>${money(p.price)}</strong><span>Себестоимость</span><strong>${money(p.cost)}</strong><span>Остаток</span><strong>${stockMl(p.stock)}</strong><span>Мин. остаток</span><strong>${stockMl(p.minStock)}</strong><span>Макс. продажа за раз</span><strong>${stockMl(p.maxSaleVolumeMl)}</strong><span>Статус</span><strong><span class="status inventory-status ${p.status === "ACTIVE" ? "active" : "archived"}">${statusTitle(p.status)}</span></strong></div></div></div>
    <div class="modal-foot">${isAdmin() ? `<button class="btn btn-secondary" data-action="edit-product" data-id="${p.id}">${icon("edit", 14)} Редактировать</button><button class="btn btn-secondary" data-action="stock-movements" data-id="${p.id}">${icon("log", 14)} История склада</button><button class="btn btn-secondary" data-action="adjust-stock" data-id="${p.id}">${icon("warehouse", 14)} Остаток</button><button class="btn ${p.status === "ARCHIVED" ? "btn-primary" : "btn-danger"}" data-action="${p.status === "ARCHIVED" ? "restore-product" : "archive-product"}" data-id="${p.id}">${icon(p.status === "ARCHIVED" ? "unlock" : "trash", 14)} ${p.status === "ARCHIVED" ? "Восстановить" : "В архив"}</button>` : ""}<button class="btn btn-primary" data-action="modal-add-to-cart" data-id="${p.id}" ${p.status !== "ACTIVE" || p.stock <= 0 ? "disabled" : ""}>${icon("cart", 14)} Добавить в чек</button></div>
  `, "lg");
}

function showProductForm(product = null) {
  const editing = Boolean(product);
  showModal(`
    <form id="product-form" data-id="${product?.id || ""}">
      <div class="modal-head"><div><h2>${editing ? "Редактировать парфюм" : "Новый парфюм"}</h2><p>${editing ? "Изменения сохраняются через PATCH /api/perfumes/{id}" : "Создание через POST /api/perfumes"}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid">
        <label>Бренд<input class="input" name="brand" required value="${escapeHtml(product?.brand || "")}"></label>
        <label>Название<input class="input" name="name" required value="${escapeHtml(product?.name || "")}"></label>
        <input type="hidden" name="volumeMl" value="${product?.volumeMl || 1}">
        <label>SKU<input class="input" name="sku" required value="${escapeHtml(product?.sku || "")}"></label>
        <label>Закупочная цена<input class="input" name="purchasePrice" type="number" min="0" step="0.01" required value="${product?.cost || 0}"></label>
        <label>Цена за 1 мл<input class="input" name="salePrice" type="number" min="0.01" step="0.01" required value="${product?.price || 0}"></label>
        <label>Фактический остаток, мл<input class="input" name="stockQuantity" type="number" min="0" step="1" required value="${product?.stock || 0}"></label>
        <label>Минимальный остаток, мл<input class="input" name="minStockQuantity" type="number" min="0" step="1" required value="${product?.minStock || 1}"></label>
        <label>Макс. продажа за раз, мл<input class="input" name="maxSaleVolumeMl" type="number" min="1" max="5000" step="1" required value="${product?.maxSaleVolumeMl || 5000}"></label>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} ${editing ? "Сохранить" : "Добавить"}</button></div>
    </form>
  `, "lg");
}

function showStockForm(product) {
  if (!product) return;
  showModal(`
    <form id="stock-form" data-id="${product.id}">
      <div class="modal-head"><div><h2>Корректировка остатка</h2><p>${escapeHtml(product.name)} · сейчас ${stockMl(product.stock)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid"><label>Изменение, мл<input class="input" name="delta" type="number" step="1" required placeholder="Например 50 или -10"></label><label>Причина<input class="input" name="reason" placeholder="Приход, списание, инвентаризация"></label></div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} Обновить остаток</button></div>
    </form>
  `, "sm");
}

async function showStockMovements(id) {
  const product = state.perfumes.find((p) => p.id === id);
  if (!product) return;

  showModal(`
    <div class="modal-head"><div><h2>История склада</h2><p>${escapeHtml(product.name)} · ${escapeHtml(product.sku)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
    <div class="modal-body"><div class="feedback feedback-info">${icon("clock", 16)} Загружаем историю склада…</div></div>
  `, "lg");

  try {
    const movements = await apiClient.get(`/perfumes/${id}/stock-movements`);
    showModal(`
      <div class="modal-head"><div><h2>История склада</h2><p>${escapeHtml(product.name)} · ${escapeHtml(product.sku)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body">
        <div class="table-scroll"><table><thead><tr><th>Дата</th><th>Изменение</th><th>Источник</th><th>Причина</th><th>Пользователь</th></tr></thead><tbody>${(movements || []).map((m) => `<tr><td>${formatDateTime(m.createdAt)}</td><td><strong class="movement-delta ${Number(m.delta) < 0 ? "negative" : "positive"}">${Number(m.delta) > 0 ? "+" : ""}${stockMl(m.delta)}</strong></td><td>${escapeHtml(m.sourceType)}${m.sourceId ? ` #${m.sourceId}` : ""}</td><td>${escapeHtml(m.reason || "—")}</td><td>${m.createdByUserId || "system"}</td></tr>`).join("") || `<tr><td colspan="5">Движений склада пока нет</td></tr>`}</tbody></table></div>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Закрыть</button></div>
    `, "lg");
  } catch (error) {
    showToast("Не удалось загрузить историю склада", error.message || "Не удалось выполнить запрос");
    closeModal();
  }
}

function showRejectRegistrationForm(id) {
  showModal(`
    <form id="reject-registration-form" data-id="${id}">
      <div class="modal-head"><div><h2>Отклонить заявку</h2><p>Причина уйдёт пользователю в Telegram и останется в истории заявки.</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid"><label>Причина отклонения<textarea class="input" name="adminComment" maxlength="500" required placeholder="Например: данные не подтверждены"></textarea></label></div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-danger" type="submit">${icon("x", 14)} Отклонить</button></div>
    </form>
  `, "sm");
}

function showWorkerRoleForm(worker) {
  if (!worker) return;
  showModal(`
    <form id="worker-role-form" data-id="${worker.id}">
      <div class="modal-head"><div><h2>Смена роли</h2><p>${escapeHtml(worker.fullName)} · сейчас ${escapeHtml(worker.role)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid"><label>Новая роль<select class="input" name="role" required><option value="TRADER" ${worker.role === "TRADER" ? "selected" : ""}>TRADER</option><option value="ADMIN" ${worker.role === "ADMIN" ? "selected" : ""}>ADMIN</option></select></label><p class="form-hint">Система не позволит убрать последнего активного ADMIN или изменить собственную роль.</p></div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} Сохранить</button></div>
    </form>
  `, "sm");
}

function activeStatusReason(nextStatus) {
  return nextStatus === "DISABLED" ? "Отключено ADMIN из web-интерфейса" : "Включено ADMIN из web-интерфейса";
}

function showExpenseForm() {
  showModal(`
    <form id="expense-form">
      <div class="modal-head"><div><h2>Новый расход</h2><p>Расход попадёт в дневной отчёт.</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid"><label>Название<input class="input" name="title" required placeholder="Например: Аренда"></label><label>Категория<input class="input" name="category" required placeholder="Аренда, упаковка, доставка"></label><label>Сумма<input class="input" name="amount" type="number" min="0.01" step="0.01" required></label><label>Комментарий<input class="input" name="comment" placeholder="Детали расхода"></label></div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} Сохранить</button></div>
    </form>
  `, "lg");
}

function showShiftModal() {
  const open = state.currentShift?.status === "OPEN";
  showModal(`
    <form id="shift-form" data-open="${open}">
      <div class="modal-head"><div><h2>${open ? "Закрытие кассы" : "Открытие кассы"}</h2><p>${open ? shiftDisplay(state.currentShift) : "Начало новой кассовой смены"}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid"><label>${open ? "Фактическая сумма в кассе" : "Сумма на старте"}<input class="input" name="cash" type="number" min="0" step="0.01" required value="0"></label>${open ? `<label>Комментарий<input class="input" name="comment" placeholder="Комментарий к закрытию"></label>` : ""}</div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn ${open ? "btn-danger" : "btn-primary"}" type="submit">${icon(open ? "lock" : "unlock", 14)} ${open ? "Закрыть" : "Открыть"}</button></div>
    </form>
  `, "sm");
}

function showToast(title, text = "") {
  const root = document.getElementById("toast-root");
  if (!root.querySelector(".toast-stack")) root.innerHTML = '<div class="toast-stack"></div>';
  const toast = document.createElement("div");
  toast.className = "toast";
  toast.innerHTML = `<span class="toast-icon">${icon("sparkles", 16)}</span><div class="toast-copy"><strong>${escapeHtml(title)}</strong>${text ? `<span>${escapeHtml(text)}</span>` : ""}</div><button class="toast-close">${icon("x", 12)}</button>`;
  root.querySelector(".toast-stack").appendChild(toast);
  toast.querySelector(".toast-close").addEventListener("click", () => toast.remove());
  setTimeout(() => {
    toast.style.opacity = "0";
    toast.style.transform = "translateY(8px)";
    setTimeout(() => toast.remove(), 220);
  }, 3500);
}

function addToCart(id) {
  if (!state.currentShift?.id || state.currentShift.status !== "OPEN") {
    showToast("Касса закрыта", "Откройте кассовую смену перед продажей");
    return;
  }
  const product = state.perfumes.find((p) => p.id === id);
  if (!product) {
    showToast("Парфюм не найден", "Обновите склад и попробуйте ещё раз");
    return;
  }
  if (product.status !== "ACTIVE") {
    showToast("Парфюм в архиве", "Архивный парфюм нельзя добавить в чек");
    return;
  }
  if (Number(product.stock || 0) <= 0) {
    showToast("Парфюм закончился", `${product.name} сейчас 0 мл. Пополните остаток на складе.`);
    return;
  }
  const existing = state.cart.find((item) => item.id === id);
  if (existing) {
    if (existing.qty < itemMaxVolume(product)) existing.qty += 1;
    else showToast("Достигнут лимит", `${product.name}: максимум ${stockMl(itemMaxVolume(product))} за раз`);
  } else {
    state.cart.push({ ...product, qty: 1 });
  }
  render();
}

document.addEventListener("click", (event) => {
  const pageButton = event.target.closest("[data-page]");
  if (pageButton && isAuthenticated()) {
    state.page = pageButton.dataset.page;
    state.sidebarOpen = false;
    state.notificationsOpen = false;
    window.scrollTo({ top: 0, behavior: "smooth" });
    render();
    return;
  }

  const paymentButton = event.target.closest("[data-payment]");
  if (paymentButton) {
    state.payment = normalizePayment(paymentButton.dataset.payment);
    render();
    return;
  }

  const filterButton = event.target.closest("[data-inventory-filter]");
  if (filterButton) {
    state.inventoryFilter = filterButton.dataset.inventoryFilter;
    render();
    return;
  }

  const registrationFilterButton = event.target.closest("[data-registration-filter]");
  if (registrationFilterButton) {
    state.registrationFilter = registrationFilterButton.dataset.registrationFilter;
    run(() => loadAdminData(false), "Заявки обновлены");
    return;
  }

  const viewButton = event.target.closest("[data-view]");
  if (viewButton) {
    state.inventoryView = viewButton.dataset.view;
    render();
    return;
  }

  if (event.target.classList.contains("modal-backdrop")) {
    closeModal();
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
    case "toggle-sidebar": state.sidebarOpen = !state.sidebarOpen; render(); break;
    case "close-sidebar": state.sidebarOpen = false; render(); break;
    case "notifications": state.notificationsOpen = !state.notificationsOpen; render(); break;
    case "read-all": state.notificationsOpen = false; render(); break;
    case "refresh": run(async () => { await loadWorkspace({ manual: true }); }, "Данные обновлены", { toastOnly: true }); break;
    case "refresh-admin": run(() => loadAdminData(false), "Админ-данные обновлены"); break;
    case "refresh-report": run(() => loadReport(false), "Отчёт обновлён"); break;
    case "add-to-cart":
    case "modal-add-to-cart": closeModal(); addToCart(id); break;
    case "increase-qty": {
      const item = state.cart.find((x) => x.id === id);
      const product = state.perfumes.find((x) => x.id === id);
      if (item && product && item.qty < itemMaxVolume(product)) item.qty += 1;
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
    case "checkout": run(async () => {
      const invalidItem = state.cart.find((item) => item.qty < 1 || item.qty > itemMaxVolume(item));
      if (invalidItem) {
        showToast("Проверьте объём", `${invalidItem.name}: доступно максимум ${stockMl(itemMaxVolume(invalidItem))}`);
        return;
      }
      const response = await apiClient.post("/sales", {
        shiftId: state.currentShift.id,
        paymentMethod: state.payment,
        items: state.cart.map((item) => ({ perfumeId: item.id, quantity: item.qty }))
      });
      state.cart = [];
      await loadWorkspace();
      showToast("Продажа проведена", `${money(response.totalAmount)} · остаток обновлён`);
    }); break;
    case "toggle-shift": showShiftModal(); break;
    case "sale-detail": showSaleDetail(id); break;
    case "product-detail": showProductDetail(id); break;
    case "add-product": showProductForm(); break;
    case "edit-product": showProductForm(state.perfumes.find((p) => p.id === id)); break;
    case "adjust-stock": showStockForm(state.perfumes.find((p) => p.id === id)); break;
    case "stock-movements": showStockMovements(id); break;
    case "archive-product": run(async () => { if (!confirm("Отправить парфюм в архив? Он исчезнет из кассы и останется только в складе/архиве.")) return; await apiClient.patch(`/perfumes/${id}/archive`); closeModal(); await loadWorkspace(); showToast("Парфюм отправлен в архив"); }); break;
    case "restore-product": run(async () => { await apiClient.patch(`/perfumes/${id}/restore`); closeModal(); await loadWorkspace(); showToast("Парфюм восстановлен"); }); break;
    case "add-expense": showExpenseForm(); break;
    case "approve-user": run(async () => { await apiClient.post(`/admin/registrations/${id}/approve`, { adminComment: "Подтверждено из web-админки" }); await loadAdminData(false); showToast("Пользователь подтверждён", "Ссылка на пароль отправлена через Telegram"); }); break;
    case "reject-user": showRejectRegistrationForm(id); break;
    case "change-worker-role": showWorkerRoleForm(state.workers.find((worker) => worker.id === id)); break;
    case "toggle-worker": run(async () => { await apiClient.patch(`/admin/workers/${id}/status`, { status: actionEl.dataset.status, reason: activeStatusReason(actionEl.dataset.status) }); await loadAdminData(false); showToast("Статус сотрудника обновлён"); }); break;
    case "logout": logout(); break;
    case "close-modal": closeModal(); break;
  }
});

document.addEventListener("input", (event) => {
  if (event.target.id === "product-search") {
    state.productQuery = event.target.value;
    renderPreservingInput("product-search", event.target.selectionStart, event.target.selectionEnd);
    return;
  }
  if (event.target.id === "inventory-search") {
    state.inventoryQuery = event.target.value;
    renderPreservingInput("inventory-search", event.target.selectionStart, event.target.selectionEnd);
    return;
  }
  const qtyInput = event.target.closest("[data-qty-input]");
  if (qtyInput) {
    const id = Number(qtyInput.dataset.id);
    const item = state.cart.find((x) => x.id === id);
    if (!item) return;
    item.qty = clampVolumeMl(qtyInput.value, 1, itemMaxVolume(item));
    renderPreservingInput(qtyInput.id, qtyInput.selectionStart, qtyInput.selectionEnd);
  }
});

document.addEventListener("change", (event) => {
  if (event.target.id === "report-date") {
    state.reportDate = event.target.value || formatDate(new Date());
    run(() => loadReport(false), "Отчёт обновлён");
  }
});

document.addEventListener("submit", (event) => {
  event.preventDefault();
  const form = event.target;
  const data = new FormData(form);

  if (form.id === "login-form") {
    run(async () => {
      const auth = await apiClient.post("/auth/login", { email: data.get("email"), password: data.get("password") });
      authStorage.save(auth);
      state.token = auth.accessToken;
      state.user = { fullName: auth.fullName, role: auth.role };
      await loadWorkspace();
      showToast("Вход выполнен", `${auth.fullName} · ${auth.role}`);
    });
  }

  if (form.id === "password-setup-form") {
    const password = data.get("password");
    if (password !== data.get("passwordRepeat")) {
      showToast("Пароли не совпадают");
      return;
    }
    run(async () => {
      await apiClient.post("/auth/password/setup", { token: data.get("token"), password });
      window.history.replaceState({}, "", "/");
      showToast("Пароль сохранён", "Теперь можно войти в web-приложение");
      render();
    });
  }

  if (form.id === "reject-registration-form") {
    run(async () => {
      await apiClient.post(`/admin/registrations/${form.dataset.id}/reject`, { adminComment: data.get("adminComment") });
      closeModal();
      await loadAdminData(false);
      showToast("Заявка отклонена", "Пользователь получит причину в Telegram");
    });
  }

  if (form.id === "worker-role-form") {
    run(async () => {
      await apiClient.patch(`/admin/workers/${form.dataset.id}/role`, { role: data.get("role") });
      closeModal();
      await loadAdminData(false);
      showToast("Роль сотрудника обновлена");
    });
  }

  if (form.id === "product-form") {
    const body = {
      brand: data.get("brand"),
      name: data.get("name"),
      volumeMl: Number(data.get("volumeMl") || 1),
      sku: data.get("sku"),
      purchasePrice: Number(data.get("purchasePrice")),
      salePrice: Number(data.get("salePrice")),
      stockQuantity: Number(data.get("stockQuantity")),
      minStockQuantity: Number(data.get("minStockQuantity")),
      maxSaleVolumeMl: Number(data.get("maxSaleVolumeMl")),
    };
    const productId = form.dataset.id;
    run(async () => {
      if (productId) await apiClient.patch(`/perfumes/${productId}`, body);
      else await apiClient.post("/perfumes", body);
      closeModal();
      await loadWorkspace();
      showToast(productId ? "Парфюм обновлён" : "Парфюм добавлен", "Склад обновлён");
    });
  }

  if (form.id === "stock-form") {
    run(async () => {
      await apiClient.post(`/perfumes/${form.dataset.id}/stock-adjustments`, { delta: Number(data.get("delta")), reason: data.get("reason") || "Ручная корректировка" });
      closeModal();
      await loadWorkspace();
      showToast("Остаток обновлён");
    });
  }

  if (form.id === "expense-form") {
    run(async () => {
      await apiClient.post("/expenses", {
        title: data.get("title"),
        category: data.get("category"),
        amount: Number(data.get("amount")),
        comment: data.get("comment")
      });
      closeModal();
      await loadWorkspace();
      showToast("Расход добавлен", "Он попадёт в отчёт дня");
    });
  }

  if (form.id === "shift-form") {
    const open = form.dataset.open === "true";
    run(async () => {
      if (open) {
        await apiClient.post(`/cash-shifts/${state.currentShift.id}/close`, { closingCash: Number(data.get("cash")), comment: data.get("comment") });
      } else {
        await apiClient.post("/cash-shifts/open", { openingCash: Number(data.get("cash")) });
      }
      closeModal();
      await loadWorkspace();
      showToast(open ? "Касса закрыта" : "Касса открыта", open ? "ADMIN получит Telegram-уведомление" : "Можно начинать продажи");
    });
  }
});

render();
loadWorkspace();
