import { apiClient, authStorage } from '../api/apiClient.js';

const iconPaths = {
  menu: '<path d="M4 7h16M4 12h16M4 17h16"/>',
  cash: '<rect x="3" y="6" width="18" height="13" rx="2"/><path d="M7 10h6M7 14h3M17 10v5"/>',
  warehouse: '<path d="m3 9 9-5 9 5-9 5-9-5Z"/><path d="m3 9 9 5 9-5M3 9v7l9 5 9-5V9M12 14v7"/>',
  package: '<path d="m3 8 9-5 9 5-9 5-9-5Z"/><path d="M3 8v8l9 5 9-5V8"/><path d="M12 13v8"/>',
  droplet: '<path d="M12 2s6 6.2 6 11a6 6 0 0 1-12 0c0-4.8 6-11 6-11Z"/>',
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
  shiftRequestPending: false,
  bootstrapped: false,
  error: "",
  user: authStorage.getUser(),
  token: authStorage.getToken(),
  currentShift: null,
  cart: [],
  payment: "CARD",
  cartDiscountAmount: 0,
  settings: { maxSaleDiscountPercent: 20 },
  productQuery: "",
  inventoryQuery: "",
  inventoryFilter: "all",
  inventoryView: "grid",
  warehouseCatalogType: "perfumes",
  perfumes: [],
  bottles: [],
  cashCatalogType: "perfumes",
  requests: [],
  registrationFilter: "PENDING",
  expenses: [],
  workers: [],
  auditLog: [],
  auditDateQuery: "",
  sales: [],
  report: null,
  reportDate: new Date().toISOString().slice(0, 10),
  reportFrom: new Date().toISOString().slice(0, 10),
  reportTo: new Date().toISOString().slice(0, 10),
  reportMode: "analysis",
  reportDetail: "sales",
  reportPeriod: "day",
  topReportFrom: new Date().toISOString().slice(0, 10),
  topReportTo: new Date().toISOString().slice(0, 10),
  topReport: null,
  reportSalesQuery: "",
  reportSalesPayment: "ALL",
  salesQuery: "",
  salesPaymentFilter: "ALL",
  periodReport: null,
  shiftReport: null,
  pagination: {
    cash: { page: 1, size: 10 },
    inventory: { page: 1, size: 10 },
    sales: { page: 1, size: 10 },
    reportSales: { page: 1, size: 10 },
    reportExpenses: { page: 1, size: 10 },
    periodBreakdown: { page: 1, size: 10 },
    topPerfumes: { page: 1, size: 10 },
    profileSales: { page: 1, size: 10 },
    requests: { page: 1, size: 10 },
    workers: { page: 1, size: 10 },
    expenses: { page: 1, size: 10 },
    auditLog: { page: 1, size: 10 },
  },
};

function createIdempotencyKey() {
  const bytes = new Uint8Array(24);
  globalThis.crypto.getRandomValues(bytes);
  return Array.from(bytes, (value) => value.toString(16).padStart(2, "0")).join("");
}

const pageSizeOptions = [5, 10, 20];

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
function percent(value) {
  const normalized = Number(value || 0);
  return new Intl.NumberFormat("ru-RU", { maximumFractionDigits: 2 }).format(normalized) + "%";
}

function maxSaleDiscountPercent() {
  return Number(state.settings?.maxSaleDiscountPercent ?? 0);
}

function cartGrossTotal() {
  return state.cart.reduce((sum, item) => sum + item.price * item.qty, 0);
}

function maxSaleDiscountAmount() {
  return cartGrossTotal() * maxSaleDiscountPercent() / 100;
}

function cartDiscountAmount() {
  return Math.min(Math.max(Number(state.cartDiscountAmount || 0), 0), maxSaleDiscountAmount());
}

function cartDiscountPercent() {
  const gross = cartGrossTotal();
  return gross <= 0 ? 0 : cartDiscountAmount() * 100 / gross;
}

function cartFinalTotal() {
  return Math.max(0, cartGrossTotal() - cartDiscountAmount());
}


function stockMl(value) {
  return `${new Intl.NumberFormat("ru-RU").format(Number(value || 0))} мл`;
}

function pieces(value) {
  return `${new Intl.NumberFormat("ru-RU").format(Number(value || 0))} шт`;
}

function stockText(item) {
  return item?.kind === "BOTTLE" ? pieces(item.stock) : stockMl(item.stock);
}

function quantityUnit(item) {
  return item?.kind === "BOTTLE" ? "шт" : "мл";
}

function unitPriceTitle(item) {
  return item?.kind === "BOTTLE" ? "за 1 шт" : "за 1 мл";
}

function cartItemKey(item) {
  return item?.key || `${item?.kind || "PERFUME"}:${item?.id}`;
}

function cartLineDomKey(item) {
  return cartItemKey(item).replace(/[^a-zA-Z0-9_-]/g, "-");
}

function cartLineTotal(item) {
  return Number(item?.price || 0) * Number(item?.qty || 0);
}

function stockTagText(p) {
  if (Number(p.stock || 0) <= 0) return "Закончился";
  if (p.stock <= p.minStock) return `Мало · ${stockText(p)}`;
  return stockText(p);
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
  if (item?.kind === "BOTTLE") {
    return Math.max(1, Number(item.stock || 0));
  }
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

function formatAuditDate(value) {
  if (!value) return "—";
  try {
    return new Intl.DateTimeFormat("ru-RU", {
      day: "2-digit",
      month: "2-digit",
      year: "2-digit"
    }).format(new Date(value));
  } catch {
    return "—";
  }
}

function formatTime(value) {
  if (!value) return "—";
  try {
    return new Intl.DateTimeFormat("ru-RU", { hour: "2-digit", minute: "2-digit" }).format(new Date(value));
  } catch {
    return "—";
  }
}

function formatDate(value) {
  if (!value) return new Date().toISOString().slice(0, 10);
  return value instanceof Date ? value.toISOString().slice(0, 10) : value;
}

function addDays(date, days) {
  const next = new Date(date);
  next.setDate(next.getDate() + days);
  return next;
}

function reportRange(type = "day", baseDate = state.reportDate || formatDate(new Date())) {
  const base = new Date(`${baseDate}T12:00:00`);
  let from = new Date(base);
  let to = new Date(base);
  if (type === "week") {
    const day = (base.getDay() + 6) % 7;
    from = addDays(base, -day);
    to = addDays(from, 6);
  } else if (type === "month") {
    from = new Date(base.getFullYear(), base.getMonth(), 1, 12);
    to = new Date(base.getFullYear(), base.getMonth() + 1, 0, 12);
  } else if (type === "quarter") {
    const quarterStartMonth = Math.floor(base.getMonth() / 3) * 3;
    from = new Date(base.getFullYear(), quarterStartMonth, 1, 12);
    to = new Date(base.getFullYear(), quarterStartMonth + 3, 0, 12);
  } else if (type === "year") {
    from = new Date(base.getFullYear(), 0, 1, 12);
    to = new Date(base.getFullYear(), 11, 31, 12);
  }
  return { from: formatDate(from), to: formatDate(to) };
}

function reportPeriodTitle(type = state.reportPeriod) {
  return ({ day: "День", week: "Неделя", month: "Месяц", quarter: "3 месяца", year: "Год", custom: "Выбранный период" })[type] || "Выбранный период";
}

function currentReportRange() {
  const from = state.reportFrom || state.reportDate || formatDate(new Date());
  const to = state.reportTo || from;
  return from <= to ? { from, to } : { from: to, to: from };
}

function currentTopRange() {
  const from = state.topReportFrom || state.reportFrom || formatDate(new Date());
  const to = state.topReportTo || from;
  return from <= to ? { from, to } : { from: to, to: from };
}

function setReportRange(from, to, period = "custom") {
  const nextFrom = from || formatDate(new Date());
  const nextTo = to || nextFrom;
  state.reportFrom = nextFrom <= nextTo ? nextFrom : nextTo;
  state.reportTo = nextFrom <= nextTo ? nextTo : nextFrom;
  state.reportDate = state.reportFrom;
  state.reportPeriod = period;
  resetPagination("reportSales");
  resetPagination("reportExpenses");
  resetPagination("periodBreakdown");
}

function setTopRange(from, to) {
  const nextFrom = from || state.topReportFrom || formatDate(new Date());
  const nextTo = to || nextFrom;
  state.topReportFrom = nextFrom <= nextTo ? nextFrom : nextTo;
  state.topReportTo = nextFrom <= nextTo ? nextTo : nextFrom;
  resetPagination("topPerfumes");
}

function reportRangeLabel(range = currentReportRange()) {
  return range.from === range.to ? range.from : `${range.from} — ${range.to}`;
}

function isWithinDateRange(value, range = currentReportRange()) {
  if (!value) return false;
  const date = formatDate(new Date(value));
  return date >= range.from && date <= range.to;
}

function sameReportDate(value) {
  if (!value) return false;
  return formatDate(new Date(value)) === state.reportDate;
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

function renderProductVisual(item, options = {}) {
  const bottleClass = options.bottleClass || "";
  const visualClass = options.visualClass ? ` ${options.visualClass}` : "";
  const image = item?.imageDataUrl
    ? `<button type="button" class="product-photo-button" data-action="open-product-photo" data-kind="${item.kind || "PERFUME"}" data-id="${item.id}" aria-label="Открыть фото ${escapeHtml(item.name || "товара")}"><img class="product-photo" src="${escapeHtml(item.imageDataUrl)}" alt="${escapeHtml(item.name || "Фото товара")}"></button>`
    : `<div class="bottle ${bottleClass}" style="--bottle-color:${item?.bottle};--cap-color:${item?.cap}"></div>`;
  return `<div class="product-visual${visualClass}" style="--visual-bg:${item?.bg || "#eee8e3"}"><span class="stock-tag ${stockTagClass(item)}">${stockTagText(item)}</span>${image}</div>`;
}

function renderThumb(item) {
  if (item?.imageDataUrl) {
    return `<img class="cart-photo" src="${escapeHtml(item.imageDataUrl)}" alt="${escapeHtml(item.name || "Фото товара")}">`;
  }
  return `<div class="mini-bottle" style="--bottle-color:${item?.bottle};--cap-color:${item?.cap}"></div>`;
}

function imageHint(entity) {
  return entity?.imageDataUrl ? "Фото уже загружено. Выберите новый файл, чтобы заменить его." : "Загрузите одно фото товара до 5 МБ.";
}

function readImageFile(file) {
  return new Promise((resolve, reject) => {
    if (!file || !file.size) {
      resolve(null);
      return;
    }
    if (!file.type.startsWith("image/")) {
      reject(new Error("Можно загрузить только изображение"));
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      reject(new Error("Фото слишком большое. Загрузите изображение до 5 МБ"));
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = String(reader.result || "");
      const image = new Image();
      image.onload = () => {
        const ratio = image.width && image.height ? image.width / image.height : 1;
        if (ratio > 4 || ratio < 0.25) {
          reject(new Error("Фото слишком вытянутое. Загрузите изображение с более обычными пропорциями"));
          return;
        }
        resolve(dataUrl);
      };
      image.onerror = () => reject(new Error("Не удалось проверить фото. Попробуйте другое изображение"));
      image.src = dataUrl;
    };
    reader.onerror = () => reject(new Error("Не удалось прочитать фото"));
    reader.readAsDataURL(file);
  });
}

function roleTitle(role) {
  if (role === "ADMIN") return "Администратор";
  if (role === "TRADER") return "Продавец";
  return "—";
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

function paymentMethodTitle(method) {
  const labels = {
    CASH: "Наличные",
    CARD: "Карта",
    TRANSFER: "Перевод",
    MIXED: "Смешанная оплата"
  };
  return labels[method] || method || "—";
}

function stockSourceTitle(sourceType, sourceId) {
  if (sourceType === "SALE") return sourceId ? `Продажа №${sourceId}` : "Продажа";
  if (sourceType === "MANUAL_ADJUSTMENT" || sourceType === "MANUAL") return "Ручная корректировка склада";
  if (sourceType === "PERFUME") return sourceId ? `Карточка парфюма №${sourceId}` : "Карточка парфюма";
  if (sourceType === "SYSTEM") return "Система";
  return "Системное изменение";
}

function stockReasonTitle(reason) {
  if (!reason) return "—";
  return String(reason)
    .replace(/^Создание парфюма: начальный остаток$/i, "Начальный остаток")
    .replace(/^Создание парфюма$/i, "Создание карточки")
    .replace(/^Изменение карточки парфюма$/i, "Изменение карточки")
    .trim();
}

function userTitle(userId) {
  if (!userId) return "Система";
  if (state.user?.id === userId) return `${state.user.fullName || "Текущий пользователь"}`;
  return `Пользователь №${userId}`;
}

function auditActionTitle(action) {
  const labels = {
    LOGIN_SUCCESS: "Вход в систему",
    LOGOUT: "Выход из системы",
    SALE_CREATED: "Проведена продажа",
    CASH_SHIFT_OPENED: "Касса открыта",
    CASH_SHIFT_CLOSED: "Касса закрыта",
    EXPENSE_CREATED: "Добавлен расход",
    PERFUME_CREATED: "Создан парфюм",
    PERFUME_UPDATED: "Изменён парфюм",
    PERFUME_ARCHIVED: "Парфюм отправлен в архив",
    PERFUME_RESTORED: "Парфюм восстановлен",
    PERFUME_STOCK_ADJUSTED: "Изменён остаток парфюма",
    BOTTLE_CREATED: "Создан флакончик",
    BOTTLE_UPDATED: "Изменён флакончик",
    BOTTLE_ARCHIVED: "Флакончик отправлен в архив",
    BOTTLE_RESTORED: "Флакончик восстановлен",
    BOTTLE_STOCK_ADJUSTED: "Изменён остаток флакончиков",
    USER_ROLE_UPDATED: "Изменена роль сотрудника",
    USER_STATUS_UPDATED: "Изменён статус сотрудника",
    REGISTRATION_APPROVED: "Заявка подтверждена",
    REGISTRATION_REJECTED: "Заявка отклонена",
    REGISTRATION_REQUEST_CREATED: "Создана заявка регистрации",
    SETTINGS_UPDATED: "Изменены настройки",
    PASSWORD_CREATED: "Создан пароль",
    AUTH_TOKEN_REFRESHED: "Обновлена сессия",
    AUTH_REFRESH_TOKEN_REJECTED: "Сессия отклонена"
  };
  return labels[action] || String(action || "—").replaceAll("_", " ").toLowerCase();
}

function auditEntityTitle(type, id) {
  const labels = { SALE: "Продажа", PERFUME: "Парфюм", BOTTLE: "Флакончик", USER: "Сотрудник", CASH_SHIFT: "Кассовая смена", EXPENSE: "Расход", REGISTRATION_REQUEST: "Заявка", APP_SETTING: "Настройка" };
  const title = labels[type] || type || "—";
  return id ? `${title} №${id}` : title;
}

function auditActorName(log) {
  return log.actorFullName || userTitle(log.actorUserId);
}

function auditActorRole(log) {
  return roleTitle(log.actorRole || "") || "—";
}

function productCountLabel(count) {
  const value = Number(count || 0);
  const mod10 = value % 10;
  const mod100 = value % 100;
  if (mod10 === 1 && mod100 !== 11) return `${value} товар`;
  if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) return `${value} товара`;
  return `${value} товаров`;
}

function saleVolumeMl(sale) {
  return (sale?.items || [])
    .filter((item) => !item.itemType || item.itemType === "PERFUME")
    .reduce((sum, item) => sum + Number(item.quantity || 0), 0);
}

function saleBottleCount(sale) {
  return (sale?.items || [])
    .filter((item) => item.itemType === "BOTTLE")
    .reduce((sum, item) => sum + Number(item.quantity || 0), 0);
}

function paginationState(key) {
  if (!state.pagination[key]) {
    state.pagination[key] = { page: 1, size: 10 };
  }
  return state.pagination[key];
}

function resetPagination(key) {
  paginationState(key).page = 1;
}

function paginate(key, items = []) {
  const config = paginationState(key);
  const size = Number(config.size || 10);
  const totalPages = Math.max(1, Math.ceil(items.length / size));
  config.page = Math.min(Math.max(1, Number(config.page || 1)), totalPages);
  const start = (config.page - 1) * size;
  return {
    items: items.slice(start, start + size),
    page: config.page,
    size,
    total: items.length,
    totalPages,
  };
}

function renderPagination(key, total, label = "записей") {
  const config = paginationState(key);
  const size = Number(config.size || 10);
  const totalPages = Math.max(1, Math.ceil(total / size));
  const page = Math.min(Math.max(1, Number(config.page || 1)), totalPages);
  if (total <= Math.min(...pageSizeOptions)) return "";
  const from = total === 0 ? 0 : (page - 1) * size + 1;
  const to = Math.min(total, page * size);
  return `<div class="pagination-bar">
    <div class="pagination-info">${from}–${to} из ${total} ${label}</div>
    <div class="pagination-size"><span>Показывать</span>${pageSizeOptions.map((option) => `<button class="pagination-size-btn ${size === option ? "active" : ""}" data-action="page-size" data-page-key="${key}" data-page-size="${option}">${option}</button>`).join("")}</div>
    <div class="pagination-actions"><button class="btn btn-secondary btn-sm" data-action="page-prev" data-page-key="${key}" ${page <= 1 ? "disabled" : ""}>Назад</button><span>${page} / ${totalPages}</span><button class="btn btn-secondary btn-sm" data-action="page-next" data-page-key="${key}" ${page >= totalPages ? "disabled" : ""}>Вперёд</button></div>
  </div>`;
}

function mapPerfume(p) {
  const colors = palette[Number(p.id || 0) % palette.length];
  return {
    kind: "PERFUME",
    key: `PERFUME:${p.id}`,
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
    imageDataUrl: p.imageDataUrl || "",
    status: p.status,
    category: p.status === "ARCHIVED" ? "Архив" : "Склад",
    notes: "Карточка парфюма",
    bg: colors[0],
    bottle: colors[1],
    cap: colors[2]
  };
}


function mapBottle(b) {
  const colors = palette[(Number(b.id || 0) + 5) % palette.length];
  return {
    kind: "BOTTLE",
    key: `BOTTLE:${b.id}`,
    id: b.id,
    brand: "Флакончик",
    name: b.name,
    volumeMl: b.volumeMl,
    price: Number(b.salePrice || 0),
    cost: Number(b.purchasePrice || 0),
    stock: Number(b.stockQuantity || 0),
    minStock: Number(b.minStockQuantity || 0),
    maxSaleVolumeMl: Number(b.stockQuantity || 0),
    sku: b.sku,
    imageDataUrl: b.imageDataUrl || "",
    status: b.status,
    category: b.status === "ARCHIVED" ? "Архив" : "Склад",
    notes: "Карточка флакончика",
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

function isLimitedByStock(product, maxVolume = itemMaxVolume(product)) {
  const stock = Number(product?.stock || 0);
  const maxSaleVolume = Number(product?.maxSaleVolumeMl || 5000);
  return stock > 0 && stock <= maxSaleVolume && maxVolume === stock;
}

function showPerfumeFinishedToast(product) {
  const available = Math.max(0, Number(product?.stock || 0));
  showToast(`${product?.kind === "BOTTLE" ? "Флакончики закончились" : "Парфюм закончился"}`, `${product?.name || "Товар"}: доступный остаток ${product?.kind === "BOTTLE" ? pieces(available) : stockMl(available)} уже добавлен в чек.`);
}

function showQuantityLimitToast(product, maxVolume) {
  if (isLimitedByStock(product, maxVolume)) {
    showPerfumeFinishedToast(product);
  } else {
    showToast("Достигнут лимит", `${product.name}: максимум ${product?.kind === "BOTTLE" ? pieces(maxVolume) : stockMl(maxVolume)} за раз`);
  }
}

function increaseCartItem(item, product) {
  if (!item || !product) return;
  const maxVolume = itemMaxVolume(product);
  if (item.qty >= maxVolume) {
    showQuantityLimitToast(product, maxVolume);
    return;
  }
  item.qty += 1;
  if (item.qty >= maxVolume) {
    showQuantityLimitToast(product, maxVolume);
  }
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

    const bottles = await apiClient.get("/bottles").catch((error) => {
      optionalErrors.push(error);
      return [];
    });
    state.bottles = (bottles || []).map(mapBottle);

    const salesSettings = await apiClient.get("/settings/sales").catch((error) => {
      optionalErrors.push(error);
      return state.settings;
    });
    state.settings = {
      ...state.settings,
      maxSaleDiscountPercent: Number(salesSettings?.maxSaleDiscountPercent ?? state.settings.maxSaleDiscountPercent ?? 0),
    };
    if (state.cartDiscountAmount > maxSaleDiscountAmount()) {
      state.cartDiscountAmount = maxSaleDiscountAmount();
    }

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
  const [requests, workers, auditLog, expenses] = await Promise.all([
    apiClient.get(`/admin/registrations${registrationQuery}`),
    apiClient.get("/admin/workers"),
    apiClient.get("/audit-log"),
    apiClient.get("/expenses"),
  ]);
  state.requests = requests || [];
  state.workers = workers || [];
  state.auditLog = auditLog || [];
  state.expenses = expenses || [];
  if (shouldRender) render();
}

async function loadTopReport(shouldRender = true) {
  if (!isAdmin()) return;
  const range = currentTopRange();
  state.topReport = await apiClient.get(`/reports/period?from=${range.from}&to=${range.to}`).catch(() => null);
  if (shouldRender) render();
}

async function loadReport(shouldRender = true) {
  if (!isAdmin()) return;
  const range = currentReportRange();
  const topRange = currentTopRange();
  const date = state.reportDate || range.from || formatDate(new Date());
  const [report, currentShift, sales, periodReport, topReport] = await Promise.all([
    apiClient.get(`/reports/daily?date=${date}`),
    apiClient.get("/cash-shifts/current").catch(() => null),
    apiClient.get("/sales").catch(() => []),
    apiClient.get(`/reports/period?from=${range.from}&to=${range.to}`).catch(() => null),
    apiClient.get(`/reports/period?from=${topRange.from}&to=${topRange.to}`).catch(() => null),
  ]);
  state.report = report;
  state.currentShift = currentShift;
  state.sales = sales || [];
  state.periodReport = periodReport;
  state.topReport = topReport;
  state.shiftReport = currentShift?.id
    ? await apiClient.get(`/reports/cash-shifts/${currentShift.id}`).catch(() => null)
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
  const catalogItems = state.cashCatalogType === "bottles" ? state.bottles : state.perfumes;
  const query = state.productQuery.toLowerCase();
  const filtered = catalogItems.filter((item) =>
    `${item.brand} ${item.name} ${item.sku}`.toLowerCase().includes(query) && item.status === "ACTIVE",
  );
  const productPage = paginate("cash", filtered);
  const shiftOpen = Boolean(state.currentShift?.id && state.currentShift.status === "OPEN");
  const shiftSalesAmount = state.shiftReport?.revenue ?? 0;
  const catalogTitle = state.cashCatalogType === "bottles" ? "Флакончики" : "Парфюмы";
  const emptyTitle = state.cashCatalogType === "bottles" ? "Нет активных флакончиков" : "Нет активных парфюмов";
  const emptyText = state.cashCatalogType === "bottles"
    ? "Добавьте флакончики в склад или проверьте поиск."
    : "Добавьте парфюмы в склад или проверьте фильтр поиска.";

  return `
    <div class="page-head">
      <div><h1 class="page-title">Новая продажа</h1><p class="page-subtitle">В чеке можно продавать парфюм в мл и флакончики в штуках.</p></div>
      <div class="page-actions">
        ${isAdmin() ? `<button class="btn btn-secondary" data-page="reports">${icon("receipt", 15)} Отчёт дня</button>` : ""}
        <button class="btn ${shiftOpen ? "btn-danger" : "btn-primary"}" data-action="toggle-shift">${icon(shiftOpen ? "lock" : "unlock", 15)} ${shiftOpen ? "Закрыть кассу" : "Открыть кассу"}</button>
      </div>
    </div>
    <div class="shift-banner ${shiftOpen ? "" : "closed"}">
      <div class="shift-state-icon">${icon(shiftOpen ? "check" : "lock", 18)}</div>
      <div class="shift-copy"><strong>${shiftOpen ? "Кассовая смена открыта" : "Кассовая смена закрыта"}</strong><span>${shiftOpen ? `${shiftDisplay(state.currentShift)} · открыта ${formatDateTime(state.currentShift.openedAt)} · старт ${money(state.currentShift.openingCash)} · продажи смены ${money(shiftSalesAmount)}` : "Откройте смену, чтобы провести продажу"}</span></div>
      <span class="status ${shiftOpen ? "" : "neutral"}">${shiftOpen ? "Активна" : "Неактивна"}</span>
    </div>
    <div class="cash-layout">
      <section class="products-section">
        <div class="catalog-switch">
          <button class="filter-chip ${state.cashCatalogType === "perfumes" ? "active" : ""}" data-cash-catalog="perfumes">${icon("droplet", 14)} Парфюмы</button>
          <button class="filter-chip ${state.cashCatalogType === "bottles" ? "active" : ""}" data-cash-catalog="bottles">${icon("package", 14)} Флакончики</button>
        </div>
        <div class="search-field">${renderSearchInput("product-search", state.productQuery, `Поиск: ${catalogTitle.toLowerCase()}…`)}</div>
        <div class="products-grid">${productPage.items.map(renderCatalogCard).join("") || renderEmptySearch(emptyTitle, emptyText)}</div>${renderPagination("cash", filtered.length, catalogTitle.toLowerCase())}
      </section>
      ${renderCart(shiftOpen)}
    </div>`;
}

function renderCatalogCard(item) {
  return item.kind === "BOTTLE" ? renderBottleCard(item) : renderProductCard(item);
}

function renderProductCard(p) {
  const unavailable = Number(p.stock || 0) <= 0 || p.status !== "ACTIVE";
  return `
    <article class="product-card ${unavailable ? "product-card-unavailable" : ""}" data-action="product-detail" data-kind="PERFUME" data-id="${p.id}" aria-disabled="${unavailable}">
      ${renderProductVisual(p)}
      <div class="product-info"><span class="product-brand">${escapeHtml(p.brand)}</span><strong class="product-name">${escapeHtml(p.name)}</strong><div class="product-meta"><span>${escapeHtml(p.sku)}</span></div><div class="product-price">${money(p.price)} / мл</div></div>
      <button type="button" class="sell-card-btn" data-action="add-to-cart" data-kind="PERFUME" data-id="${p.id}" ${unavailable ? "disabled" : ""}>${icon("cart", 14)} Продать</button>
    </article>`;
}


function renderBottleCard(b) {
  const unavailable = Number(b.stock || 0) <= 0 || b.status !== "ACTIVE";
  return `
    <article class="product-card bottle-card ${unavailable ? "product-card-unavailable" : ""}" data-action="product-detail" data-kind="BOTTLE" data-id="${b.id}" aria-disabled="${unavailable}">
      ${renderProductVisual(b, { bottleClass: "small-bottle" })}
      <div class="product-info"><span class="product-brand">Флакончик · ${stockMl(b.volumeMl)}</span><strong class="product-name">${escapeHtml(b.name)}</strong><div class="product-meta"><span>${escapeHtml(b.sku)}</span></div><div class="product-price">${money(b.price)} / шт</div></div>
      <button type="button" class="sell-card-btn" data-action="add-to-cart" data-kind="BOTTLE" data-id="${b.id}" ${unavailable ? "disabled" : ""}>${icon("cart", 14)} Продать</button>
    </article>`;
}

function renderCart(shiftOpen) {
  const gross = cartGrossTotal();
  const discountAmountValue = cartDiscountAmount();
  const maxDiscountAmountValue = maxSaleDiscountAmount();
  const finalTotal = cartFinalTotal();
  return `
    <aside class="cart-panel">
      <div class="cart-head"><div><h2>Чек продажи</h2><p>${state.cart.length ? productCountLabel(state.cart.length) : "Пока пусто"}</p></div><span class="status ${shiftOpen ? "" : "neutral"}">${shiftOpen ? "Открыто" : "Закрыто"}</span></div>
      <div class="cart-list">${state.cart.map(renderCartItem).join("") || renderEmptyCart()}</div>
      <div class="payment-grid">
        ${[["CASH", "banknote", "Наличные"], ["CARD", "card", "Карта"], ["TRANSFER", "split", "Перевод"], ["MIXED", "receipt", "Смешанная"]].map(([method, ico, label]) => `<button class="payment-option ${state.payment === method ? "active" : ""}" data-payment="${method}">${icon(ico, 16)}<span>${label}</span></button>`).join("")}
      </div>
      <div class="discount-box">
        <label for="cart-discount">Скидка, сом</label>
        <div class="discount-input-row"><input id="cart-discount" class="input" type="number" min="0" max="${maxDiscountAmountValue}" step="1" value="${discountAmountValue}" ${!state.cart.length ? "disabled" : ""}><span>макс. ${money(maxDiscountAmountValue)} · ${percent(maxSaleDiscountPercent())}</span></div>
      </div>
      <div class="cart-summary detailed">
        <div class="summary-lines">
          <span>Сумма</span><strong id="cart-gross-total">${money(gross)}</strong>
          <span>Скидка</span><strong id="cart-discount-amount">${money(discountAmountValue)}</strong>
          <span>К оплате</span><strong id="cart-final-total" class="summary-total">${money(finalTotal)}</strong>
        </div>
        <button class="btn btn-primary" data-action="checkout" ${!state.cart.length || !shiftOpen ? "disabled" : ""}>${icon("check", 15)} Провести продажу</button>
      </div>
    </aside>`;
}

function renderCartItem(item) {
  const key = cartItemKey(item);
  return `
    <div class="cart-item">
      <div class="cart-thumb" style="--thumb-bg:${item.bg}">${renderThumb(item)}</div>
      <div class="cart-item-copy"><strong>${escapeHtml(item.name)}</strong><span>${escapeHtml(item.brand)} · ${money(item.price)} ${unitPriceTitle(item)}</span><div class="cart-line-total"><span>Сумма товара</span><strong data-line-total-key="${escapeHtml(key)}">${money(cartLineTotal(item))}</strong></div></div>
      <div class="qty-control"><button data-action="decrease-qty" data-key="${key}">−</button><input id="qty-${cartLineDomKey(item)}" class="qty-input" data-qty-input data-key="${key}" type="number" min="1" max="${itemMaxVolume(item)}" step="1" value="${item.qty}" aria-label="Количество"><span>${quantityUnit(item)}</span><button data-action="increase-qty" data-key="${key}">+</button></div>
    </div>`;
}

function renderEmptyCart() {
  return `<div class="empty-cart"><div class="empty-cart-icon">${icon("cart", 30)}</div><strong>Чек пуст</strong><span>Выберите парфюм или флакончик из каталога.</span></div>`;
}

function updateCartSummaryDom() {
  const grossEl = document.getElementById("cart-gross-total");
  const discountEl = document.getElementById("cart-discount-amount");
  const finalEl = document.getElementById("cart-final-total");
  if (grossEl) grossEl.textContent = money(cartGrossTotal());
  const discountInput = document.getElementById("cart-discount");
  if (state.cartDiscountAmount > maxSaleDiscountAmount()) {
    state.cartDiscountAmount = maxSaleDiscountAmount();
  }
  if (discountInput && Number(discountInput.value || 0) > maxSaleDiscountAmount()) {
    discountInput.value = cartDiscountAmount();
  }
  if (discountEl) discountEl.textContent = money(cartDiscountAmount());
  document.querySelectorAll("[data-line-total-key]").forEach((element) => {
    const item = state.cart.find((cartItem) => cartItemKey(cartItem) === element.dataset.lineTotalKey);
    if (item) element.textContent = money(cartLineTotal(item));
  });
  if (finalEl) finalEl.textContent = money(cartFinalTotal());
}

function updateCartItemDom(item) {
  if (!item) return;
  const key = cartItemKey(item);
  document.querySelectorAll("[data-qty-input]").forEach((input) => {
    if (input.dataset.key === key) input.value = item.qty;
  });
  updateCartSummaryDom();
}

function renderPreservingScroll() {
  const scrollY = window.scrollY || document.documentElement.scrollTop || 0;
  render();
  requestAnimationFrame(() => window.scrollTo(0, scrollY));
}

function renderWarehouse() {
  const isBottleStock = state.warehouseCatalogType === "bottles";
  const items = isBottleStock ? state.bottles : state.perfumes;
  const query = state.inventoryQuery.toLowerCase();
  const filtered = items.filter((item) => {
    const matchQuery = `${item.brand} ${item.name} ${item.sku}`.toLowerCase().includes(query);
    const matchFilter = state.inventoryFilter === "all"
      || (state.inventoryFilter === "low" && item.status === "ACTIVE" && item.stock <= item.minStock)
      || (state.inventoryFilter === "archived" && item.status === "ARCHIVED");
    return matchQuery && matchFilter;
  });
  const lowCount = items.filter((item) => item.status === "ACTIVE" && item.stock <= item.minStock).length;
  const archiveCount = items.filter((item) => item.status === "ARCHIVED").length;
  const inventoryPage = paginate("inventory", filtered);
  const title = isBottleStock ? "Склад флакончиков" : "Склад парфюмов";
  const subtitle = isBottleStock ? "Флакончики учитываются в штуках и продаются вместе с парфюмом." : "Складской остаток ведётся в мл.";
  const addAction = isBottleStock ? "add-bottle" : "add-product";
  const addText = isBottleStock ? "Добавить флакончик" : "Добавить парфюм";
  const noun = isBottleStock ? "флакончиков" : "парфюмов";

  return `
    <div class="page-head"><div><h1 class="page-title">${title}</h1><p class="page-subtitle">${subtitle}</p></div>${isAdmin() ? `<div class="page-actions"><button class="btn btn-primary" data-action="${addAction}">${icon("plus", 15)} ${addText}</button></div>` : ""}</div>
    <div class="warehouse-tabs">
      <button class="filter-chip ${state.warehouseCatalogType === "perfumes" ? "active" : ""}" data-warehouse-catalog="perfumes">${icon("droplet", 14)} Парфюмы</button>
      <button class="filter-chip ${state.warehouseCatalogType === "bottles" ? "active" : ""}" data-warehouse-catalog="bottles">${icon("package", 14)} Флакончики</button>
    </div>
    <div class="inventory-controls">
      <div class="search-field">${renderSearchInput("inventory-search", state.inventoryQuery, isBottleStock ? "Поиск по флакончикам…" : "Поиск по складу…")}</div>
      <button class="filter-chip ${state.inventoryFilter === "all" ? "active" : ""}" data-inventory-filter="all">${icon("grid", 14)} Все <b>${items.length}</b></button>
      <button class="filter-chip ${state.inventoryFilter === "low" ? "active warning" : "warning"}" data-inventory-filter="low">${icon("alert", 14)} Низкий остаток <b>${lowCount}</b></button>
      <button class="filter-chip ${state.inventoryFilter === "archived" ? "active muted" : "muted"}" data-inventory-filter="archived">${icon("lock", 14)} Архив <b>${archiveCount}</b></button>
      <div class="view-toggle"><button class="${state.inventoryView === "grid" ? "active" : ""}" data-view="grid">${icon("grid", 15)}</button><button class="${state.inventoryView === "list" ? "active" : ""}" data-view="list">${icon("list", 15)}</button></div>
    </div>
    ${state.inventoryView === "list" ? renderInventoryTable(inventoryPage.items) : `<div class="inventory-grid">${inventoryPage.items.map(renderInventoryCard).join("") || renderEmptySearch("Ничего не найдено", `Измените фильтр или добавьте ${isBottleStock ? "флакончик" : "парфюм"}.`)}</div>`}${renderPagination("inventory", filtered.length, noun)}`;
}

function renderInventoryCard(item) {
  if (item.kind === "BOTTLE") {
    return `
      <article class="inventory-card compact-inventory-card" data-action="product-detail" data-kind="BOTTLE" data-id="${item.id}">
        ${renderProductVisual(item, { bottleClass: "small-bottle", visualClass: "inventory-visual" })}
        <div class="inventory-card-body"><div class="inventory-card-top"><span class="product-brand brand-label">Флакончик · ${stockMl(item.volumeMl)}</span><span class="status inventory-status ${item.status === "ACTIVE" ? "active" : "archived"}">${statusTitle(item.status)}</span></div><h3>${escapeHtml(item.name)}</h3><div class="inventory-specs compact-specs"><span>SKU</span><strong>${escapeHtml(item.sku)}</strong><span>Цена за 1 шт</span><strong>${money(item.price)}</strong><span>Остаток</span><strong>${pieces(item.stock)}</strong></div></div>
      </article>`;
  }
  return `
    <article class="inventory-card compact-inventory-card" data-action="product-detail" data-kind="PERFUME" data-id="${item.id}">
      ${renderProductVisual(item, { visualClass: "inventory-visual" })}
      <div class="inventory-card-body"><div class="inventory-card-top"><span class="product-brand brand-label">${escapeHtml(item.brand)}</span><span class="status inventory-status ${item.status === "ACTIVE" ? "active" : "archived"}">${statusTitle(item.status)}</span></div><h3>${escapeHtml(item.name)}</h3><div class="inventory-specs compact-specs"><span>SKU</span><strong>${escapeHtml(item.sku)}</strong><span>Цена за 1 мл</span><strong>${money(item.price)}</strong><span>Остаток</span><strong>${stockMl(item.stock)}</strong></div></div>
    </article>`;
}

function renderInventoryTable(items) {
  const isBottleStock = state.warehouseCatalogType === "bottles";
  const rows = items.map((item) => {
    const unitPrice = item.kind === "BOTTLE" ? "Цена за 1 шт" : "Цена за 1 мл";
    return `<tr data-action="product-detail" data-kind="${item.kind}" data-id="${item.id}"><td><div class="table-product"><div class="cart-thumb" style="--thumb-bg:${item.bg}">${renderThumb(item)}</div><div><strong>${escapeHtml(item.name)}</strong><span>${item.kind === "BOTTLE" ? `Флакончик · ${stockMl(item.volumeMl)}` : escapeHtml(item.brand)}</span></div></div></td><td>${escapeHtml(item.sku)}</td><td>${item.kind === "BOTTLE" ? pieces(item.stock) : stockMl(item.stock)}</td><td>${money(item.price)}</td><td><span class="status inventory-status ${item.status === "ACTIVE" ? "active" : "archived"}">${statusTitle(item.status)}</span></td></tr>`;
  }).join("");
  return `<div class="inventory-table-wrap"><table><thead><tr><th>${isBottleStock ? "Флакончик" : "Парфюм"}</th><th>SKU</th><th>Остаток</th><th>${isBottleStock ? "Цена за 1 шт" : "Цена за 1 мл"}</th><th>Статус</th></tr></thead><tbody>${rows}</tbody></table></div>`;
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
      <div class="request-list">${paginate("requests", state.requests).items.map(renderRequest).join("") || renderEmptySearch("Нет заявок", "Для выбранного статуса заявок нет.")}</div>${renderPagination("requests", state.requests.length, "заявок")}
    </section>`;
}

function metricCard(title, value, caption, ico, options = {}) {
  const attrs = options.action ? ` data-action="${options.action}"${options.detail ? ` data-detail="${options.detail}"` : ""}` : "";
  const interactive = options.action ? " metric-card-clickable" : "";
  return `<article class="metric-card${interactive}"${attrs}><span class="metric-icon">${icon(ico, 18)}</span><div><strong>${value}</strong><span>${title}</span><small>${caption}</small></div></article>`;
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
  const range = currentReportRange();
  const tabs = [
    ["analysis", "Анализ периода"],
    ["shift", "Кассовая смена"],
    ["top", "Топ парфюмов"],
    ["sales", "Последние продажи"],
  ];
  const content = state.reportMode === "shift"
    ? renderShiftReportPanel()
    : state.reportMode === "top"
      ? renderTopPerfumesPanel()
      : state.reportMode === "sales"
        ? renderRecentSalesPanel()
        : renderReportAnalysis(range);
  return `
    <div class="page-head"><div><h1 class="page-title">Отчёты</h1><p class="page-subtitle">Анализируйте продажи, расходы и кассовые смены за любой период.</p></div></div>
    <div class="report-view-tabs">${tabs.map(([value, label]) => `<button class="filter-pill ${state.reportMode === value ? "active" : ""}" data-report-mode="${value}">${label}</button>`).join("")}</div>
    ${content}`;
}

function renderReportAnalysis(range = currentReportRange()) {
  const report = state.periodReport;
  const salesCount = report?.salesCount ?? state.report?.salesCount ?? 0;
  const revenue = report?.revenue ?? state.report?.revenue ?? 0;
  const expenses = report?.expenses ?? state.report?.expenses ?? 0;
  const profit = report?.profit ?? state.report?.profit ?? 0;
  return `
    <section class="panel report-range-panel">
      <div class="panel-head"><div><h2>Анализ периода</h2><p>${escapeHtml(reportRangeLabel(range))}</p></div></div>
      <div class="report-range-form report-range-form-two">
        <label>Дата начала<input class="input" id="report-from" type="date" value="${escapeHtml(range.from)}"></label>
        <label>Дата конца<input class="input" id="report-to" type="date" value="${escapeHtml(range.to)}"></label>
      </div>
    </section>
    <div class="dashboard-grid">
      ${metricCard("Продаж", salesCount, "открыть список", "receipt", { action: "report-detail", detail: "sales" })}
      ${metricCard("Выручка", money(revenue), "за выбранный период", "cash")}
      ${metricCard("Расходы", money(expenses), "открыть список", "expense", { action: "report-detail", detail: "expenses" })}
      ${metricCard("Прибыль", money(profit), "после себестоимости и расходов", "arrowUp")}
    </div>
    ${renderReportDetailPanel()}
    ${renderPeriodAnalytics(report, range)}`;
}

function renderTopPerfumesPanel() {
  const range = currentTopRange();
  const report = state.topReport || state.periodReport;
  const topItems = report?.topPerfumes || [];
  const page = paginate("topPerfumes", topItems);
  const startIndex = (page.page - 1) * page.size;
  const rows = page.items.map((item, index) => `
    <tr>
      <td><strong>${startIndex + index + 1}</strong></td>
      <td><strong>${escapeHtml(item.name || "Парфюм")}</strong><br><span class="table-muted">${escapeHtml(item.brand || "—")} · ${escapeHtml(item.sku || "—")}</span></td>
      <td>${stockMl(item.soldItems)}</td>
      <td>${money(item.revenue)}</td>
    </tr>`).join("");
  return `<section class="panel period-report">
    <div class="panel-head"><div><h2>Топ парфюмов</h2><p>${escapeHtml(reportRangeLabel(range))}</p></div></div>
    <div class="report-range-form report-range-form-two">
      <label>Дата начала<input class="input" id="top-from" type="date" value="${escapeHtml(range.from)}"></label>
      <label>Дата конца<input class="input" id="top-to" type="date" value="${escapeHtml(range.to)}"></label>
    </div>
    <div class="table-scroll"><table><thead><tr><th>№</th><th>Парфюм</th><th>Продано</th><th>Выручка</th></tr></thead><tbody>${rows || `<tr><td colspan="4">За выбранный период продаж нет</td></tr>`}</tbody></table></div>${renderPagination("topPerfumes", topItems.length, "позиций")}
  </section>`;
}

function renderRecentSalesPanel() {
  return `<section class="panel"><div class="panel-head"><h2>Последние продажи</h2><p>Поиск и фильтр по всем загруженным продажам.</p></div>${renderSalesTable()}</section>`;
}

function renderShiftReportPanel() {
  const shiftReport = state.shiftReport;
  const shiftNumber = state.currentShift?.dailyShiftNumber || shiftReport?.shiftId;
  const shiftSeller = state.currentShift?.openedByFullName || "продавец не указан";
  const shiftClosed = state.currentShift?.status === "CLOSED";
  const shiftTitle = shiftClosed ? "Итог закрытой смены" : "Отчёт текущей смены";
  const actualCashHint = shiftClosed ? "введено при закрытии" : "появится после закрытия";
  const differenceHint = shiftClosed ? "факт - должно быть" : "появится после закрытия";
  if (!shiftReport) {
    return `<section class="panel"><div class="empty-state"><strong>Нет данных по смене</strong><p>Откройте или закройте кассовую смену, чтобы увидеть отчёт.</p></div></section>`;
  }
  const nonCashSales = Math.max(0, Number(shiftReport.revenue || 0) - Number(shiftReport.cashSales || 0));
  return `<section class="panel"><div class="panel-head shift-report-head"><h2>${shiftTitle} №${shiftNumber}</h2><p class="seller-badge">Продавец: <strong>${escapeHtml(shiftSeller)}</strong></p></div><div class="dashboard-grid compact-grid">${metricCard("Продажи смены", money(shiftReport.revenue), `${shiftReport.salesCount || 0} операций`, "receipt")}${metricCard("Парфюм", stockMl(shiftReport.soldItems), "продано в мл", "warehouse")}${metricCard("Флакончики", pieces(shiftReport.soldBottles || 0), "продано шт", "package")}${metricCard("Наличные оплаты", money(shiftReport.cashSales), "деньги в кассе", "banknote")}${metricCard("Безналичные оплаты", money(nonCashSales), "карта, перевод, смешанная", "card")}${metricCard("Начальная сумма кассы", money(shiftReport.openingCash), "при открытии смены", "cash")}${metricCard("Фактически в кассе", moneyOrDash(shiftReport.closingCash), actualCashHint, "lock")}${metricCard("Разница", moneyOrDash(shiftReport.difference), differenceHint, "alert")}</div></section>`;
}

function renderReportDetailPanel() {
  if (!state.reportDetail) return "";
  const range = currentReportRange();
  if (state.reportDetail === "expenses") {
    const expenses = state.expenses.filter((expense) => isWithinDateRange(expense.createdAt, range));
    const page = paginate("reportExpenses", expenses);
    const rows = page.items.map((expense) => `<tr><td>${escapeHtml(expense.title || "Расход")}</td><td>${escapeHtml(expense.category || "—")}</td><td>${money(expense.amount)}</td><td>${escapeHtml(expense.comment || "—")}</td><td>${formatDateTime(expense.createdAt)}</td></tr>`).join("");
    return `<section class="panel report-detail-panel"><div class="panel-head"><h2>Расходы за период</h2><p>${escapeHtml(reportRangeLabel(range))}</p></div><div class="table-scroll"><table><thead><tr><th>Название</th><th>Категория</th><th>Сумма</th><th>Комментарий</th><th>Время</th></tr></thead><tbody>${rows || `<tr><td colspan="5">Расходов за выбранный период нет</td></tr>`}</tbody></table></div>${renderPagination("reportExpenses", expenses.length, "расходов")}</section>`;
  }
  const query = state.reportSalesQuery.trim().toLowerCase();
  const payment = state.reportSalesPayment || "ALL";
  const sales = state.sales
    .filter((sale) => isWithinDateRange(sale.createdAt, range))
    .filter((sale) => payment === "ALL" || sale.paymentMethod === payment)
    .filter((sale) => {
      if (!query) return true;
      const haystack = [sale.shiftDailyNumber, sale.shiftId, sale.traderFullName, sale.paymentMethod, paymentMethodTitle(sale.paymentMethod), sale.totalAmount, saleVolumeMl(sale)]
        .join(" ")
        .toLowerCase();
      return haystack.includes(query);
    });
  const page = paginate("reportSales", sales);
  const rows = page.items.map((sale) => {
    const shift = sale.shiftDailyNumber ? `№${sale.shiftDailyNumber}` : `#${sale.shiftId}`;
    const seller = escapeHtml(sale.traderFullName || `Продавец #${sale.traderId || "—"}`);
    return `<tr class="clickable-row" data-action="sale-detail" data-id="${sale.id}" tabindex="0"><td><strong>${shift}</strong><br><span class="table-muted">${seller}</span></td><td>${paymentMethodTitle(sale.paymentMethod)}</td><td>${money(sale.totalAmount)}</td><td>${stockMl(saleVolumeMl(sale))}</td><td>${formatDateTime(sale.createdAt)}</td></tr>`;
  }).join("");
  return `<section class="panel report-detail-panel"><div class="panel-head"><h2>Продажи за период</h2><p>${escapeHtml(reportRangeLabel(range))}</p></div>${renderSalesFilters("report")}<div class="table-scroll"><table><thead><tr><th>Смена / продавец</th><th>Оплата</th><th>Сумма</th><th>Объём</th><th>Время</th></tr></thead><tbody>${rows || `<tr><td colspan="5">Продаж за выбранный период нет</td></tr>`}</tbody></table></div>${renderPagination("reportSales", sales.length, "продаж")}</section>`;
}

function renderPeriodAnalytics(report, range = currentReportRange()) {
  if (!report) {
    return `<section class="panel period-report"><div class="panel-head"><div><h2>Таблицы отчётности</h2><p>${escapeHtml(reportRangeLabel(range))}</p></div></div><div class="empty-state"><strong>Данные периода пока недоступны</strong><p>Обновите отчёт или выберите другой период.</p></div></section>`;
  }

  const breakdown = report.dailyBreakdown || [];
  const breakdownPage = paginate("periodBreakdown", breakdown);
  const breakdownRows = breakdownPage.items.map((day) => `<tr><td>${escapeHtml(day.date)}</td><td>${day.salesCount || 0}</td><td>${stockMl(day.soldItems)}</td><td>${money(day.revenue)}</td><td>${money(day.expenses)}</td><td>${money(day.profit)}</td></tr>`).join("");
  const paymentRows = (report.payments || []).map((payment) => `<tr><td>${escapeHtml(payment.title || paymentMethodTitle(payment.paymentMethod))}</td><td>${payment.salesCount || 0}</td><td>${money(payment.amount)}</td></tr>`).join("");
  const topRows = (report.topPerfumes || []).map((item) => `<tr><td><strong>${escapeHtml(item.name || "Парфюм")}</strong><br><span class="table-muted">${escapeHtml(item.brand || "—")} · ${escapeHtml(item.sku || "—")}</span></td><td>${stockMl(item.soldItems)}</td><td>${money(item.revenue)}</td></tr>`).join("");

  const summaryRows = [
    ["Период", reportPeriodTitle(), "Даты", `${escapeHtml(range.from)} — ${escapeHtml(range.to)}`],
    ["Продаж", report.salesCount || 0, "Продано", stockMl(report.soldItems)],
    ["Выручка", money(report.revenue), "Скидки", money(report.discountAmount)],
    ["Средний чек", money(report.averageReceipt), "Чистая прибыль", money(report.profit)],
  ].map(([leftTitle, leftValue, rightTitle, rightValue]) => `<tr><th>${leftTitle}</th><td>${leftValue}</td><th>${rightTitle}</th><td>${rightValue}</td></tr>`).join("");

  return `<section class="panel period-report">
    <div class="panel-head period-report-head"><div><h2>Таблицы отчётности</h2><p>${escapeHtml(reportRangeLabel(range))}</p></div></div>
    <div class="period-report-body">
      <div class="table-scroll summary-table-wrap"><table class="summary-table"><tbody>${summaryRows}</tbody></table></div>
      <div class="analytics-columns analytics-columns-single"><div><h3>Оплата</h3><div class="table-scroll"><table><thead><tr><th>Способ</th><th>Продаж</th><th>Сумма</th></tr></thead><tbody>${paymentRows || `<tr><td colspan="3">Оплат за период нет</td></tr>`}</tbody></table></div></div></div>
      <h3>Динамика по дням</h3><div class="table-scroll"><table><thead><tr><th>Дата</th><th>Продаж</th><th>Объём</th><th>Выручка</th><th>Расходы</th><th>Прибыль</th></tr></thead><tbody>${breakdownRows || `<tr><td colspan="6">Данных за период нет</td></tr>`}</tbody></table></div>${renderPagination("periodBreakdown", breakdown.length, "дней")}
    </div>
  </section>`;
}

function renderSalesFilters(scope = "recent") {
  const inputId = scope === "report" ? "report-sales-search" : "sales-search";
  const selectId = scope === "report" ? "report-sales-payment" : "sales-payment";
  const query = scope === "report" ? state.reportSalesQuery : state.salesQuery;
  const payment = scope === "report" ? state.reportSalesPayment : state.salesPaymentFilter;
  return `<div class="table-filters"><label class="searchbar table-search">${renderSearchInput(inputId, query, "Поиск по смене, продавцу, оплате или сумме...")}</label><label class="table-filter-select"><span>Оплата</span><select class="input" id="${selectId}"><option value="ALL" ${payment === "ALL" ? "selected" : ""}>Все способы</option><option value="CASH" ${payment === "CASH" ? "selected" : ""}>Наличные</option><option value="CARD" ${payment === "CARD" ? "selected" : ""}>Карта</option><option value="TRANSFER" ${payment === "TRANSFER" ? "selected" : ""}>Перевод</option><option value="MIXED" ${payment === "MIXED" ? "selected" : ""}>Смешанная оплата</option></select></label></div>`;
}

function filteredSalesList() {
  const query = state.salesQuery.trim().toLowerCase();
  const payment = state.salesPaymentFilter || "ALL";
  return state.sales
    .filter((sale) => payment === "ALL" || sale.paymentMethod === payment)
    .filter((sale) => {
      if (!query) return true;
      const haystack = [sale.shiftDailyNumber, sale.shiftId, sale.traderFullName, sale.paymentMethod, paymentMethodTitle(sale.paymentMethod), sale.totalAmount, saleVolumeMl(sale), formatDateTime(sale.createdAt)]
        .join(" ")
        .toLowerCase();
      return haystack.includes(query);
    });
}

function renderSalesTable() {
  const filtered = filteredSalesList();
  const page = paginate("sales", filtered);
  const rows = page.items.map((s) => {
    const shift = s.shiftDailyNumber ? `№${s.shiftDailyNumber}` : `#${s.shiftId}`;
    const seller = escapeHtml(s.traderFullName || `Продавец #${s.traderId || "—"}`);
    return `<tr class="clickable-row" data-action="sale-detail" data-id="${s.id}" tabindex="0" aria-label="Открыть детали продажи"><td><strong>${shift}</strong><br><span class="table-muted">${seller}</span></td><td>${paymentMethodTitle(s.paymentMethod)}</td><td>${money(s.totalAmount)}</td><td>${stockMl(saleVolumeMl(s))}</td><td>${formatDateTime(s.createdAt)}</td></tr>`;
  }).join("");
  return `${renderSalesFilters("recent")}<div class="table-scroll"><table><thead><tr><th>Смена / продавец</th><th>Оплата</th><th>Сумма</th><th>Объём</th><th>Дата</th></tr></thead><tbody>${rows || `<tr><td colspan="5">Продаж по выбранным фильтрам нет</td></tr>`}</tbody></table></div>${renderPagination("sales", filtered.length, "продаж")}`;
}

function renderWorkers() {
  const page = paginate("workers", state.workers);
  return `
    <div class="page-head"><div><h1 class="page-title">Работники</h1><p class="page-subtitle">Статус сотрудников влияет на возможность входа в систему.</p></div></div>
    <div class="workers-grid">${page.items.map(renderWorker).join("") || renderEmptySearch("Работников нет", "Создайте их через Telegram-регистрацию и подтверждение.")}</div>${renderPagination("workers", state.workers.length, "сотрудников")}`;
}

function renderWorker(worker) {
  const active = worker.status === "ACTIVE";
  return `<article class="worker-card"><div class="worker-top"><div class="worker-avatar">${initials(worker.fullName)}</div><div class="worker-copy"><strong>${escapeHtml(worker.fullName)}</strong><span>${worker.role} · ${escapeHtml(worker.email)}</span></div><span class="status ${active ? "" : "neutral"}">${statusTitle(worker.status)}</span></div><div class="worker-stats"><div class="worker-stat"><span>Телефон</span><strong>${escapeHtml(worker.phone || "—")}</strong></div><div class="worker-stat"><span>Роль</span><strong>${worker.role}</strong></div></div><div style="display:flex;gap:7px;margin-top:13px;flex-wrap:wrap"><button class="btn btn-secondary btn-sm" data-action="change-worker-role" data-id="${worker.id}">${icon("users", 12)} Сменить роль</button><button class="btn ${active ? "btn-danger" : "btn-primary"} btn-sm" data-action="toggle-worker" data-id="${worker.id}" data-status="${active ? "DISABLED" : "ACTIVE"}">${icon(active ? "lock" : "unlock", 12)} ${active ? "Отключить" : "Включить"}</button></div></article>`;
}

function renderExpenses() {
  const page = paginate("expenses", state.expenses);
  return `
    <div class="page-head"><div><h1 class="page-title">Расходы</h1><p class="page-subtitle">Расходы учитываются в дневном отчёте.</p></div><div class="page-actions"><button class="btn btn-primary" data-action="add-expense">${icon("plus", 15)} Добавить расход</button></div></div>
    <section class="panel"><div class="table-scroll"><table><thead><tr><th>Название</th><th>Категория</th><th>Сумма</th><th>Комментарий</th><th>Дата</th></tr></thead><tbody>${page.items.map((e) => `<tr><td>${escapeHtml(e.title)}</td><td>${escapeHtml(e.category)}</td><td>${money(e.amount)}</td><td>${escapeHtml(e.comment || "—")}</td><td>${formatDateTime(e.createdAt)}</td></tr>`).join("") || `<tr><td colspan="5">Расходов пока нет</td></tr>`}</tbody></table></div>${renderPagination("expenses", state.expenses.length, "расходов")}</section>`;
}

function renderLog() {
  const dateQuery = state.auditDateQuery || "";
  const filtered = state.auditLog.filter((log) => !dateQuery || formatDate(new Date(log.createdAt)) === dateQuery);
  const page = paginate("auditLog", filtered);
  const rows = page.items.map((log) => {
    const actorButton = log.actorUserId
      ? `<button class="table-link" data-action="audit-user-source" data-id="${log.actorUserId}"><strong>${escapeHtml(auditActorName(log))}</strong><span>${escapeHtml(auditActorRole(log))}</span></button>`
      : `<div class="table-user"><strong>Система</strong><span>автоматическое действие</span></div>`;
    const entityButton = log.entityId
      ? `<button class="table-link" data-action="audit-entity-source" data-entity-type="${escapeHtml(log.entityType || "")}" data-id="${log.entityId}"><strong>${escapeHtml(auditEntityTitle(log.entityType, log.entityId))}</strong><span>открыть источник</span></button>`
      : `<span class="table-muted">${escapeHtml(auditEntityTitle(log.entityType, null))}</span>`;
    return `<tr><td><strong class="date-mobile-visible">${formatAuditDate(log.createdAt)}</strong><br><span class="table-muted">${formatTime(log.createdAt)}</span></td><td>${actorButton}</td><td>${escapeHtml(auditActionTitle(log.action))}</td><td>${entityButton}</td><td>${escapeHtml(log.details || "—")}</td></tr>`;
  }).join("");
  return `
    <div class="page-head"><div><h1 class="page-title">Журнал действий</h1><p class="page-subtitle">Здесь видны важные действия пользователей в системе.</p></div><div class="page-actions"><button class="btn btn-secondary" data-action="refresh-admin">${icon("refreshCw", 15)} Обновить</button></div></div>
    <section class="panel"><div class="table-filters"><label class="table-filter-select"><span>Дата</span><input class="input" id="audit-date" type="date" value="${escapeHtml(dateQuery)}"></label>${dateQuery ? `<button class="btn btn-secondary btn-sm" data-action="clear-audit-date">${icon("x", 13)} Сбросить дату</button>` : ""}</div><div class="table-scroll"><table><thead><tr><th>Дата</th><th>Пользователь</th><th>Действие</th><th>Источник</th><th>Детали</th></tr></thead><tbody>${rows || `<tr><td colspan="5">Действий за выбранную дату нет</td></tr>`}</tbody></table></div>${renderPagination("auditLog", filtered.length, "записей")}</section>`;
}

function renderSettings() {
  return `
    <div class="page-head"><div><h1 class="page-title">Настройки</h1><p class="page-subtitle">Настройки продаж и системных ограничений.</p></div></div>
    <section class="panel">
      <form id="sales-settings-form" class="settings-form">
        <div class="panel-head"><h2>Скидки продаж</h2><p>ADMIN задаёт максимальный процент скидки, который можно использовать в кассе.</p></div>
        <label>Максимальная скидка, %<input class="input" name="maxSaleDiscountPercent" type="number" min="0" max="100" step="0.01" value="${maxSaleDiscountPercent()}" required></label>
        <div class="modal-foot settings-actions"><button class="btn btn-primary" type="submit">${icon("check", 14)} Сохранить настройки</button></div>
      </form>
    </section>
    <section class="panel"><div class="setting-row"><div class="setting-copy"><strong>Telegram Bot</strong><span>Уведомления отправляются через Telegram при важных событиях.</span></div><span class="status">Активен</span></div><div class="setting-row"><div class="setting-copy"><strong>Авторизация</strong><span>Доступ к системе защищён ролями ADMIN и TRADER.</span></div><span class="status">Активна</span></div></section>`;
}

function renderProfile() {
  const myId = Number(state.user?.id || 0);
  const myName = String(state.user?.fullName || "").trim().toLowerCase();
  const ownSales = state.sales.filter((sale) => {
    if (myId && Number(sale.traderId || 0) === myId) return true;
    return myName && String(sale.traderFullName || "").trim().toLowerCase() === myName;
  });
  const total = ownSales.reduce((sum, sale) => sum + Number(sale.totalAmount || 0), 0);
  const volume = ownSales.reduce((sum, sale) => sum + saleVolumeMl(sale), 0);
  const bottles = ownSales.reduce((sum, sale) => sum + saleBottleCount(sale), 0);
  const page = paginate("profileSales", ownSales);
  const rows = page.items.map((sale) => {
    const shift = sale.shiftDailyNumber ? `№${sale.shiftDailyNumber}` : `#${sale.shiftId}`;
    return `<tr class="clickable-row" data-action="sale-detail" data-id="${sale.id}" tabindex="0"><td><strong>${formatAuditDate(sale.createdAt)}</strong><br><span class="table-muted">${formatTime(sale.createdAt)}</span></td><td><strong>${shift}</strong></td><td>${paymentMethodTitle(sale.paymentMethod)}</td><td>${money(sale.totalAmount)}</td><td>${stockMl(saleVolumeMl(sale))}<br><span class="table-muted">${pieces(saleBottleCount(sale))}</span></td></tr>`;
  }).join("");
  return `<div class="page-head"><div><h1 class="page-title">Личный кабинет</h1><p class="page-subtitle">Данные текущей сессии и ваши продажи.</p></div></div>
    <section class="panel profile-panel"><div class="profile-hero"><div class="avatar xl">${initials(state.user?.fullName)}</div><div><h2>${escapeHtml(state.user?.fullName || "Пользователь")}</h2><p>${roleTitle(state.user?.role)}</p></div></div><button class="btn btn-danger" data-action="logout">${icon("logout", 14)} Выйти из системы</button></section>
    <section class="panel"><div class="panel-head"><div><h2>Мои продажи</h2><p>Показаны только продажи текущего пользователя.</p></div></div><div class="dashboard-grid compact-grid">${metricCard("Моих продаж", ownSales.length, "операций", "receipt")}${metricCard("Сумма", money(total), "личная выручка", "cash")}${metricCard("Парфюм", stockMl(volume), "продано в мл", "warehouse")}${metricCard("Флакончики", pieces(bottles), "продано шт", "package")}</div><div class="table-scroll"><table><thead><tr><th>Дата</th><th>Смена</th><th>Оплата</th><th>Сумма</th><th>Товары</th></tr></thead><tbody>${rows || `<tr><td colspan="5">У вас пока нет продаж</td></tr>`}</tbody></table></div>${renderPagination("profileSales", ownSales.length, "продаж")}</section>`;
}

function renderNotifications() {
  return `<aside class="notifications-panel"><div class="notifications-head"><strong>Уведомления</strong><button class="btn btn-ghost btn-sm" data-action="read-all">Закрыть</button></div>${state.requests.length ? state.requests.slice(0, 5).map((r) => `<div class="notification-item"><span>${icon("telegram", 16)}</span><div><strong>Новая заявка</strong><p>${escapeHtml(r.fullName)} · ${r.requestedRole}</p></div></div>`).join("") : `<div class="notification-item"><span>${icon("check", 16)}</span><div><strong>Нет новых уведомлений</strong><p>Активных заявок сейчас нет.</p></div></div>`}</aside>`;
}

function renderEmptySearch(title = "Ничего не найдено", text = "Попробуйте изменить запрос.") {
  return `<div class="empty-state"><div class="empty-icon">${icon("search", 28)}</div><strong>${title}</strong><p>${text}</p></div>`;
}

function buildPerfumeRequestBody(product, imageDataUrl = product?.imageDataUrl || null) {
  return {
    brand: product.brand,
    name: product.name,
    volumeMl: Number(product.volumeMl || 1),
    sku: product.sku,
    purchasePrice: Number(product.cost || 1),
    salePrice: Number(product.price || 1),
    stockQuantity: Number(product.stock || 0),
    minStockQuantity: Number(product.minStock || 0),
    maxSaleVolumeMl: Number(product.maxSaleVolumeMl || 5000),
    imageDataUrl,
  };
}

function buildBottleRequestBody(bottle, imageDataUrl = bottle?.imageDataUrl || null) {
  return {
    name: bottle.name,
    volumeMl: Number(bottle.volumeMl || 1),
    sku: bottle.sku,
    purchasePrice: Number(bottle.cost || 1),
    salePrice: Number(bottle.price || 1),
    stockQuantity: Number(bottle.stock || 0),
    minStockQuantity: Number(bottle.minStock || 0),
    imageDataUrl,
  };
}

function findCatalogItem(kind, id) {
  const catalog = kind === "BOTTLE" ? state.bottles : state.perfumes;
  return catalog.find((item) => item.id === Number(id));
}

function showProductPhoto(kind, id) {
  const item = findCatalogItem(kind, id);
  if (!item?.imageDataUrl) return;
  showModal(`
    <div class="modal-head"><div><h2>Фото товара</h2><p>${escapeHtml(item.name)} · ${escapeHtml(item.sku)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
    <div class="modal-body image-preview"><img src="${escapeHtml(item.imageDataUrl)}" alt="${escapeHtml(item.name)}"></div>
  `, "lg image-modal");
}

function chooseAndUploadPhoto(kind, id) {
  const item = findCatalogItem(kind, id);
  if (!item) return;
  const input = document.createElement("input");
  input.type = "file";
  input.accept = "image/*";
  input.addEventListener("change", () => {
    const file = input.files?.[0];
    if (!file) return;
    run(async () => {
      const imageDataUrl = await readImageFile(file);
      if (kind === "BOTTLE") {
        await apiClient.patch(`/bottles/${id}`, buildBottleRequestBody(item, imageDataUrl));
      } else {
        await apiClient.patch(`/perfumes/${id}`, buildPerfumeRequestBody(item, imageDataUrl));
      }
      await loadWorkspace();
      showToast(item.imageDataUrl ? "Фото заменено" : "Фото добавлено", `${item.name}: карточка обновлена`);
      kind === "BOTTLE" ? showBottleDetail(Number(id)) : showProductDetail(Number(id));
    });
  }, { once: true });
  input.click();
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
        <td><strong>${escapeHtml(item.name || "Товар")}</strong><br><span>${escapeHtml(item.brand || "—")} · ${escapeHtml(item.sku || "SKU не найден")}</span></td>
        <td>${new Intl.NumberFormat("ru-RU").format(Number(item.quantity || 0))} ${item.unitLabel || "мл"}</td>
        <td>${money(item.unitPrice)} / ${item.unitLabel || "мл"}</td>
        <td>${money(item.lineTotal)}</td>
      </tr>`).join("");

    showModal(`
      <div class="modal-head"><div><h2>Детали продажи</h2><p>${sale.shiftDailyNumber ? `Смена №${sale.shiftDailyNumber}` : `Смена #${sale.shiftId}`} · ${escapeHtml(sale.traderFullName || `Продавец #${sale.traderId || "—"}`)} · ${paymentMethodTitle(sale.paymentMethod)} · ${formatDateTime(sale.createdAt)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body">
        <div class="dashboard-grid compact-grid">
          ${metricCard("Сумма до скидки", money(sale.grossAmount ?? sale.totalAmount), "по позициям чека", "receipt")}
          ${metricCard("Скидка", money(sale.discountAmount), `${percent(sale.discountPercent || 0)} от суммы`, "expense")}
          ${metricCard("К оплате", money(sale.totalAmount), "итоговая сумма", "cash")}
          ${metricCard("Объём", stockMl(saleVolumeMl(sale)), "продано всего", "warehouse")}
          ${metricCard("Продавец", sale.traderFullName || `#${sale.traderId}`, "ответственный", "user")}
        </div>
        <div class="table-scroll sale-detail-table"><table><thead><tr><th>Товар</th><th>Количество</th><th>Цена</th><th>Сумма</th></tr></thead><tbody>${rows || `<tr><td colspan="4">Позиции продажи не найдены</td></tr>`}</tbody></table></div>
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
  const showCartButton = state.page === "cash";
  showModal(`
    <div class="modal-head"><div><h2>Карточка парфюма</h2><p>${escapeHtml(p.sku)}</p></div><button class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
    <div class="modal-body product-detail">${renderProductVisual(p, { visualClass: "detail-visual" })}<div class="detail-info"><span class="product-brand">${escapeHtml(p.brand)}</span><h3>${escapeHtml(p.name)}</h3><p>${escapeHtml(p.notes)}</p><div class="inventory-specs"><span>Цена за 1 мл</span><strong>${money(p.price)}</strong><span>Закупочная цена за 1 мл</span><strong>${money(p.cost)}</strong><span>Остаток</span><strong>${stockMl(p.stock)}</strong><span>Мин. остаток</span><strong>${stockMl(p.minStock)}</strong><span>Макс. продажа за раз</span><strong>${stockMl(p.maxSaleVolumeMl)}</strong><span>Статус</span><strong><span class="status inventory-status ${p.status === "ACTIVE" ? "active" : "archived"}">${statusTitle(p.status)}</span></strong></div></div></div>
    <div class="modal-foot product-actions">${isAdmin() ? `<button class="btn btn-secondary" data-action="edit-product" data-id="${p.id}">${icon("edit", 14)} Редактировать</button><button class="btn btn-secondary" data-action="replace-product-photo" data-kind="PERFUME" data-id="${p.id}">${icon("plus", 14)} ${p.imageDataUrl ? "Заменить фото" : "Добавить фото"}</button><button class="btn btn-secondary" data-action="stock-movements" data-id="${p.id}">${icon("log", 14)} История склада</button><button class="btn btn-secondary" data-action="adjust-stock" data-id="${p.id}">${icon("warehouse", 14)} Остаток</button><button class="btn ${p.status === "ARCHIVED" ? "btn-primary" : "btn-danger"}" data-action="${p.status === "ARCHIVED" ? "restore-product" : "archive-product"}" data-id="${p.id}">${icon(p.status === "ARCHIVED" ? "unlock" : "trash", 14)} ${p.status === "ARCHIVED" ? "Восстановить" : "В архив"}</button>` : ""}${showCartButton ? `<button class="btn btn-primary" data-action="modal-add-to-cart" data-kind="PERFUME" data-id="${p.id}" ${p.status !== "ACTIVE" || p.stock <= 0 ? "disabled" : ""}>${icon("cart", 14)} Продать</button>` : ""}</div>
  `, "lg");
}


function showBottleDetail(id) {
  const b = state.bottles.find((item) => item.id === id);
  if (!b) return;
  showModal(`
    <div class="modal-head"><div><h2>Карточка флакончика</h2><p>${escapeHtml(b.sku)}</p></div><button class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
    <div class="modal-body product-detail">${renderProductVisual(b, { bottleClass: "small-bottle", visualClass: "detail-visual" })}<div class="detail-info"><span class="product-brand">Флакончик</span><h3>${escapeHtml(b.name)}</h3><p>${escapeHtml(b.notes)}</p><div class="inventory-specs"><span>SKU</span><strong>${escapeHtml(b.sku)}</strong><span>Объём</span><strong>${stockMl(b.volumeMl)}</strong><span>Цена за 1 шт</span><strong>${money(b.price)}</strong><span>Закупочная цена за 1 шт</span><strong>${money(b.cost)}</strong><span>Остаток</span><strong>${pieces(b.stock)}</strong><span>Мин. остаток</span><strong>${pieces(b.minStock)}</strong><span>Статус</span><strong><span class="status inventory-status ${b.status === "ACTIVE" ? "active" : "archived"}">${statusTitle(b.status)}</span></strong></div></div></div>
    <div class="modal-foot product-actions">${isAdmin() ? `<button class="btn btn-secondary" data-action="edit-bottle" data-id="${b.id}">${icon("edit", 14)} Редактировать</button><button class="btn btn-secondary" data-action="replace-bottle-photo" data-kind="BOTTLE" data-id="${b.id}">${icon("plus", 14)} ${b.imageDataUrl ? "Заменить фото" : "Добавить фото"}</button><button class="btn btn-secondary" data-action="adjust-bottle-stock" data-id="${b.id}">${icon("warehouse", 14)} Остаток</button><button class="btn ${b.status === "ARCHIVED" ? "btn-primary" : "btn-danger"}" data-action="${b.status === "ARCHIVED" ? "restore-bottle" : "archive-bottle"}" data-id="${b.id}">${icon(b.status === "ARCHIVED" ? "unlock" : "trash", 14)} ${b.status === "ARCHIVED" ? "Восстановить" : "В архив"}</button>` : ""}${state.page === "cash" ? `<button class="btn btn-primary" data-action="modal-add-to-cart" data-kind="BOTTLE" data-id="${b.id}" ${b.status !== "ACTIVE" || b.stock <= 0 ? "disabled" : ""}>${icon("cart", 14)} Продать</button>` : ""}</div>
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
        <label>Закупочная цена за 1 мл<input class="input" name="purchasePrice" type="number" min="1" step="1" required value="${product?.cost || 0}"></label>
        <label>Цена за 1 мл<input class="input" name="salePrice" type="number" min="1" step="1" required value="${product?.price || 0}"></label>
        <label>Фактический остаток, мл<input class="input" name="stockQuantity" type="number" min="0" step="1" required value="${product?.stock || 0}"></label>
        <label>Минимальный остаток, мл<input class="input" name="minStockQuantity" type="number" min="0" step="1" required value="${product?.minStock || 1}"></label>
        <label>Макс. продажа за раз, мл<input class="input" name="maxSaleVolumeMl" type="number" min="1" max="5000" step="1" required value="${product?.maxSaleVolumeMl || 5000}"></label>
        <label class="file-input-label">Фото парфюма<input class="input" name="imageFile" type="file" accept="image/*"><input type="hidden" name="imageDataUrl" value="${escapeHtml(product?.imageDataUrl || "")}"><span class="form-hint">${imageHint(product)}</span></label>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} ${editing ? "Сохранить" : "Добавить"}</button></div>
    </form>
  `, "lg");
}

function showBottleForm(bottle = null) {
  const editing = Boolean(bottle);
  showModal(`
    <form id="bottle-form" data-id="${bottle?.id || ""}">
      <div class="modal-head"><div><h2>${editing ? "Редактировать флакончик" : "Новый флакончик"}</h2><p>Флакончики продаются в штуках вместе с парфюмом.</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid">
        <label>Название<input class="input" name="name" required value="${escapeHtml(bottle?.name || "")}" placeholder="Флакончик 10 мл"></label>
        <label>Объём, мл<input class="input" name="volumeMl" type="number" min="1" max="5000" step="1" required value="${bottle?.volumeMl || 10}"></label>
        <label>SKU<input class="input" name="sku" required value="${escapeHtml(bottle?.sku || "")}" placeholder="BTL-010"></label>
        <label>Закупочная цена за 1 шт<input class="input" name="purchasePrice" type="number" min="1" step="1" required value="${bottle?.cost || 1}"></label>
        <label>Цена за 1 шт<input class="input" name="salePrice" type="number" min="1" step="1" required value="${bottle?.price || 1}"></label>
        <label>Фактический остаток, шт<input class="input" name="stockQuantity" type="number" min="0" step="1" required value="${bottle?.stock || 0}"></label>
        <label>Минимальный остаток, шт<input class="input" name="minStockQuantity" type="number" min="0" step="1" required value="${bottle?.minStock || 0}"></label>
        <label class="file-input-label">Фото флакончика<input class="input" name="imageFile" type="file" accept="image/*"><input type="hidden" name="imageDataUrl" value="${escapeHtml(bottle?.imageDataUrl || "")}"><span class="form-hint">${imageHint(bottle)}</span></label>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} ${editing ? "Сохранить" : "Добавить"}</button></div>
    </form>
  `, "lg");
}

function showBottleStockForm(bottle) {
  if (!bottle) return;
  showModal(`
    <form id="bottle-stock-form" data-id="${bottle.id}" data-current-stock="${Number(bottle.stock || 0)}">
      <div class="modal-head"><div><h2>Остаток флакончиков</h2><p>${escapeHtml(bottle.name)} · сейчас ${pieces(bottle.stock)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid">
        <label>Операция<select class="input" name="operation" required><option value="RECEIPT">Приход</option><option value="WRITE_OFF">Списание</option><option value="INVENTORY">Инвентаризация</option></select></label>
        <label>Количество, шт<input class="input" name="amount" type="number" min="1" step="1" required placeholder="Введите число без + и -"></label>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} Обновить остаток</button></div>
    </form>
  `, "sm");
}

function showStockForm(product) {
  if (!product) return;
  showModal(`
    <form id="stock-form" data-id="${product.id}" data-current-stock="${Number(product.stock || 0)}">
      <div class="modal-head"><div><h2>Корректировка остатка</h2><p>${escapeHtml(product.name)} · сейчас ${stockMl(product.stock)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid">
        <label>Операция<select class="input" name="operation" required><option value="RECEIPT">Приход</option><option value="WRITE_OFF">Списание</option><option value="INVENTORY">Инвентаризация</option></select></label>
        <label>Количество, мл<input class="input" name="amount" type="number" min="1" step="1" required placeholder="Введите число без + и -"></label>
      </div>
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
        <div class="table-scroll"><table><thead><tr><th>Дата</th><th>Изменение</th><th>Источник</th><th>Причина</th><th>Кто сделал</th></tr></thead><tbody>${(movements || []).map((m) => `<tr><td>${formatDateTime(m.createdAt)}</td><td><strong class="movement-delta ${Number(m.delta) < 0 ? "negative" : "positive"}">${Number(m.delta) > 0 ? "+" : ""}${stockMl(m.delta)}</strong></td><td>${escapeHtml(stockSourceTitle(m.sourceType, m.sourceId))}</td><td>${escapeHtml(stockReasonTitle(m.reason))}</td><td>${escapeHtml(userTitle(m.createdByUserId))}</td></tr>`).join("") || `<tr><td colspan="5">Движений склада пока нет</td></tr>`}</tbody></table></div>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Закрыть</button></div>
    `, "lg");
  } catch (error) {
    showToast("Не удалось загрузить историю склада", error.message || "Не удалось выполнить запрос");
    closeModal();
  }
}

function showArchiveConfirm(product) {
  if (!product) return;
  showModal(`
    <div class="modal-head"><div><h2>Отправить в архив?</h2><p>${escapeHtml(product.name)} останется в складе и исчезнет из кассы.</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
    <div class="modal-body"><div class="archive-confirm-card"><span class="archive-confirm-icon">${icon("trash", 22)}</span><div><strong>${escapeHtml(product.brand)} ${escapeHtml(product.name)}</strong><p>После архивации парфюм нельзя будет продать, пока ADMIN не восстановит его из архива.</p></div></div></div>
    <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button type="button" class="btn btn-danger" data-action="archive-confirm" data-id="${product.id}">${icon("trash", 14)} В архив</button></div>
  `, "sm");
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
      <div class="modal-body form-grid"><label>Новая роль<select class="input" name="role" required><option value="TRADER" ${worker.role === "TRADER" ? "selected" : ""}>TRADER</option><option value="ADMIN" ${worker.role === "ADMIN" ? "selected" : ""}>ADMIN</option></select></label><p class="form-hint">Нельзя изменить собственную роль или оставить систему без активного администратора.</p></div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} Сохранить</button></div>
    </form>
  `, "sm");
}

function showWorkerInfo(userId) {
  const worker = state.workers.find((item) => Number(item.id) === Number(userId));
  if (!worker) {
    showToast("Сотрудник не найден", "Обновите список работников и попробуйте ещё раз");
    return;
  }
  const active = worker.status === "ACTIVE";
  showModal(`
    <div class="modal-head"><div><h2>${escapeHtml(worker.fullName)}</h2><p>${roleTitle(worker.role)} · ${escapeHtml(worker.email || "без email")}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
    <div class="modal-body">
      <div class="profile-hero compact-profile"><div class="avatar xl">${initials(worker.fullName)}</div><div><h3>${escapeHtml(worker.fullName)}</h3><p>${escapeHtml(worker.phone || "телефон не указан")}</p><span class="status ${active ? "" : "neutral"}">${statusTitle(worker.status)}</span></div></div>
    </div>
    <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Закрыть</button>${isAdmin() ? `<button type="button" class="btn btn-primary" data-action="change-worker-role" data-id="${worker.id}">${icon("users", 14)} Сменить роль</button>` : ""}</div>
  `, "sm");
}

function activeStatusReason(nextStatus) {
  return nextStatus === "DISABLED" ? "Отключено ADMIN из web-интерфейса" : "Включено ADMIN из web-интерфейса";
}

function showExpenseForm() {
  showModal(`
    <form id="expense-form">
      <div class="modal-head"><div><h2>Новый расход</h2><p>Расход попадёт в дневной отчёт.</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid"><label>Название<input class="input" name="title" required placeholder="Например: Аренда"></label><label>Категория<select class="input" name="category" required><option value="Аренда">Аренда</option><option value="Упаковка">Упаковка</option><option value="Доставка">Доставка</option><option value="Другое">Другое</option></select></label><label>Сумма<input class="input" name="amount" type="number" min="1" step="1" required></label><label>Комментарий<input class="input" name="comment" placeholder="Детали расхода"></label></div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} Сохранить</button></div>
    </form>
  `, "lg");
}

function showShiftModal() {
  if (state.shiftRequestPending) {
    showToast("Операция уже выполняется", "Дождитесь завершения текущего действия с кассой.");
    return;
  }
  const open = state.currentShift?.status === "OPEN";
  showModal(`
    <form id="shift-form" data-open="${open}">
      <div class="modal-head"><div><h2>${open ? "Закрытие кассы" : "Открытие кассы"}</h2><p>${open ? shiftDisplay(state.currentShift) : "Начало новой кассовой смены"}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid"><label>${open ? "Фактическая сумма в кассе" : "Сумма на старте"}<input class="input" name="cash" type="number" min="0" step="0.01" required value="0"></label>${open ? `<label>Комментарий<input class="input" name="comment" placeholder="Комментарий к закрытию"></label>` : ""}</div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn ${open ? "btn-danger" : "btn-primary"}" type="submit" ${state.shiftRequestPending ? "disabled" : ""}>${icon(open ? "lock" : "unlock", 14)} ${open ? "Закрыть" : "Открыть"}</button></div>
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

function addToCart(id, kind = "PERFUME") {
  if (!state.currentShift?.id || state.currentShift.status !== "OPEN") {
    showToast("Касса закрыта", "Откройте кассовую смену перед продажей");
    return;
  }
  const catalog = kind === "BOTTLE" ? state.bottles : state.perfumes;
  const product = catalog.find((p) => p.id === id);
  const productTitle = kind === "BOTTLE" ? "Флакончик" : "Парфюм";
  if (!product) {
    showToast(`${productTitle} не найден`, "Обновите данные и попробуйте ещё раз");
    return;
  }
  if (product.status !== "ACTIVE") {
    showToast(`${productTitle} в архиве`, "Архивную карточку нельзя добавить в чек");
    return;
  }
  if (Number(product.stock || 0) <= 0) {
    showToast(`${productTitle} закончился`, `${product.name} сейчас 0 ${quantityUnit(product)}. Пополните остаток на складе.`);
    return;
  }
  const key = cartItemKey(product);
  const existing = state.cart.find((item) => cartItemKey(item) === key);
  if (existing) {
    increaseCartItem(existing, product);
  } else {
    const cartItem = { ...product, key, qty: 1 };
    state.cart.push(cartItem);
    if (itemMaxVolume(product) === 1 && isLimitedByStock(product, 1)) {
      showPerfumeFinishedToast(product);
    }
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
    resetPagination("inventory");
    render();
    return;
  }


  const warehouseCatalogButton = event.target.closest("[data-warehouse-catalog]");
  if (warehouseCatalogButton) {
    state.warehouseCatalogType = warehouseCatalogButton.dataset.warehouseCatalog || "perfumes";
    state.inventoryFilter = "all";
    resetPagination("inventory");
    render();
    return;
  }

  const cashCatalogButton = event.target.closest("[data-cash-catalog]");
  if (cashCatalogButton) {
    state.cashCatalogType = cashCatalogButton.dataset.cashCatalog || "perfumes";
    resetPagination("cash");
    render();
    return;
  }

  const registrationFilterButton = event.target.closest("[data-registration-filter]");
  if (registrationFilterButton) {
    state.registrationFilter = registrationFilterButton.dataset.registrationFilter;
    resetPagination("requests");
    run(() => loadAdminData(false), "Заявки обновлены");
    return;
  }

  const reportModeButton = event.target.closest("[data-report-mode]");
  if (reportModeButton) {
    state.reportMode = reportModeButton.dataset.reportMode;
    render();
    return;
  }

  const reportPeriodButton = event.target.closest("[data-report-period]");
  if (reportPeriodButton) {
    const period = reportPeriodButton.dataset.reportPeriod;
    const range = reportRange(period, state.reportTo || formatDate(new Date()));
    setReportRange(range.from, range.to, period);
    run(() => loadReport(false), "Отчёт обновлён");
    return;
  }

  const viewButton = event.target.closest("[data-view]");
  if (viewButton) {
    state.inventoryView = viewButton.dataset.view;
    resetPagination("inventory");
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

  if (action === "page-size") {
    const key = actionEl.dataset.pageKey;
    const size = Number(actionEl.dataset.pageSize || 10);
    paginationState(key).size = size;
    resetPagination(key);
    render();
    return;
  }
  if (action === "page-prev" || action === "page-next") {
    const key = actionEl.dataset.pageKey;
    const config = paginationState(key);
    config.page += action === "page-next" ? 1 : -1;
    render();
    return;
  }

  if (action === "report-detail") {
    state.reportDetail = actionEl.dataset.detail || "sales";
    resetPagination("reportSales");
    resetPagination("reportExpenses");
    render();
    return;
  }

  if (action === "audit-user-source") {
    showWorkerInfo(id);
    return;
  }

  if (action === "audit-entity-source") {
    const entityType = actionEl.dataset.entityType;
    if (entityType === "SALE") showSaleDetail(id);
    else if (entityType === "PERFUME") showProductDetail(id);
    else if (entityType === "BOTTLE") showBottleDetail(id);
    else if (entityType === "USER") showWorkerInfo(id);
    else showToast("Источник без карточки", "Для этого типа действия отдельная карточка пока не открывается.");
    return;
  }

  if (action === "clear-audit-date") {
    state.auditDateQuery = "";
    resetPagination("auditLog");
    render();
    return;
  }

  switch (action) {
    case "toggle-sidebar": state.sidebarOpen = !state.sidebarOpen; render(); break;
    case "close-sidebar": state.sidebarOpen = false; render(); break;
    case "notifications": state.notificationsOpen = !state.notificationsOpen; render(); break;
    case "read-all": state.notificationsOpen = false; render(); break;
    case "refresh": run(async () => { await loadWorkspace({ manual: true }); }, "Данные обновлены", { toastOnly: true }); break;
    case "refresh-admin": run(() => loadAdminData(false), "Админ-данные обновлены"); break;
    case "refresh-report": run(() => loadReport(false), "Отчёт обновлён"); break;
    case "add-to-cart":
    case "modal-add-to-cart":
      closeModal();
      addToCart(id, actionEl.dataset.kind || "PERFUME");
      break;
    case "increase-qty": {
      const key = actionEl.dataset.key;
      const item = state.cart.find((x) => cartItemKey(x) === key);
      increaseCartItem(item, item);
      updateCartItemDom(item);
      break;
    }
    case "decrease-qty": {
      const key = actionEl.dataset.key;
      const item = state.cart.find((x) => cartItemKey(x) === key);
      if (item && item.qty > 1) {
        item.qty -= 1;
        updateCartItemDom(item);
      } else {
        state.cart = state.cart.filter((x) => cartItemKey(x) !== key);
        renderPreservingScroll();
      }
      break;
    }
    case "checkout": run(async () => {
      const invalidItem = state.cart.find((item) => item.qty < 1 || item.qty > itemMaxVolume(item));
      if (invalidItem) {
        showToast("Проверьте объём", `${invalidItem.name}: доступно максимум ${invalidItem.kind === "BOTTLE" ? pieces(itemMaxVolume(invalidItem)) : stockMl(itemMaxVolume(invalidItem))}`);
        return;
      }
      const idempotencyKey = createIdempotencyKey();
      const response = await apiClient.post("/sales", {
        shiftId: state.currentShift.id,
        paymentMethod: state.payment,
        discountAmount: cartDiscountAmount(),
        items: state.cart.map((item) => item.kind === "BOTTLE"
          ? { itemType: "BOTTLE", bottleId: item.id, quantity: item.qty }
          : { itemType: "PERFUME", perfumeId: item.id, quantity: item.qty })
      }, { headers: { "Idempotency-Key": idempotencyKey } });
      state.cart = [];
      state.cartDiscountAmount = 0;
      await loadWorkspace();
      showToast("Продажа проведена", `${money(response.totalAmount)} · остаток обновлён`);
    }); break;
    case "toggle-shift": showShiftModal(); break;
    case "sale-detail": showSaleDetail(id); break;
    case "open-product-photo": showProductPhoto(actionEl.dataset.kind || "PERFUME", id); break;
    case "replace-product-photo": chooseAndUploadPhoto("PERFUME", id); break;
    case "replace-bottle-photo": chooseAndUploadPhoto("BOTTLE", id); break;
    case "product-detail": actionEl.dataset.kind === "BOTTLE" ? showBottleDetail(id) : showProductDetail(id); break;
    case "add-product": showProductForm(); break;
    case "add-bottle": showBottleForm(); break;
    case "edit-product": showProductForm(state.perfumes.find((p) => p.id === id)); break;
    case "edit-bottle": showBottleForm(state.bottles.find((b) => b.id === id)); break;
    case "adjust-stock": showStockForm(state.perfumes.find((p) => p.id === id)); break;
    case "adjust-bottle-stock": showBottleStockForm(state.bottles.find((b) => b.id === id)); break;
    case "stock-movements": showStockMovements(id); break;
    case "archive-product": showArchiveConfirm(state.perfumes.find((p) => p.id === id)); break;
    case "archive-confirm": run(async () => { await apiClient.patch(`/perfumes/${id}/archive`); closeModal(); await loadWorkspace(); showToast("Парфюм отправлен в архив"); }); break;
    case "restore-product": run(async () => { await apiClient.patch(`/perfumes/${id}/restore`); closeModal(); await loadWorkspace(); showToast("Парфюм восстановлен"); }); break;
    case "archive-bottle": run(async () => { await apiClient.patch(`/bottles/${id}/archive`); closeModal(); await loadWorkspace(); showToast("Флакончик отправлен в архив"); }); break;
    case "restore-bottle": run(async () => { await apiClient.patch(`/bottles/${id}/restore`); closeModal(); await loadWorkspace(); showToast("Флакончик восстановлен"); }); break;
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
    resetPagination("cash");
    renderPreservingInput("product-search", event.target.selectionStart, event.target.selectionEnd);
    return;
  }
  if (event.target.id === "inventory-search") {
    state.inventoryQuery = event.target.value;
    resetPagination("inventory");
    renderPreservingInput("inventory-search", event.target.selectionStart, event.target.selectionEnd);
    return;
  }
  if (event.target.id === "sales-search") {
    state.salesQuery = event.target.value;
    resetPagination("sales");
    renderPreservingInput("sales-search", event.target.selectionStart, event.target.selectionEnd);
    return;
  }
  if (event.target.id === "report-sales-search") {
    state.reportSalesQuery = event.target.value;
    resetPagination("reportSales");
    renderPreservingInput("report-sales-search", event.target.selectionStart, event.target.selectionEnd);
    return;
  }
  if (event.target.id === "cart-discount") {
    const maxDiscount = maxSaleDiscountAmount();
    const rawDiscount = Number(event.target.value || 0);
    const nextDiscount = Math.min(Math.max(rawDiscount, 0), maxDiscount);
    if (rawDiscount > maxDiscount) {
      showToast("Скидка выше лимита", `Максимальная скидка для этой продажи ${money(maxDiscount)} (${percent(maxSaleDiscountPercent())})`);
      event.target.value = nextDiscount;
    }
    state.cartDiscountAmount = nextDiscount;
    updateCartSummaryDom();
    return;
  }
  const qtyInput = event.target.closest("[data-qty-input]");
  if (qtyInput) {
    const key = qtyInput.dataset.key;
    const item = state.cart.find((x) => cartItemKey(x) === key);
    if (!item) return;
    const maxVolume = itemMaxVolume(item);
    const nextQty = clampVolumeMl(qtyInput.value, 1, maxVolume);
    if (Number(qtyInput.value || 0) > maxVolume) {
      showQuantityLimitToast(item, maxVolume);
      qtyInput.value = nextQty;
    }
    item.qty = nextQty;
    updateCartSummaryDom();
  }
});

document.addEventListener("keydown", (event) => {
  const row = event.target.closest?.(".clickable-row[data-action='sale-detail']");
  if (!row || (event.key !== "Enter" && event.key !== " ")) return;
  event.preventDefault();
  showSaleDetail(Number(row.dataset.id));
});

document.addEventListener("change", (event) => {
  if (event.target.id === "report-from" || event.target.id === "report-to") {
    setReportRange(
      document.getElementById("report-from")?.value || state.reportFrom,
      document.getElementById("report-to")?.value || state.reportTo,
      "custom"
    );
    run(() => loadReport(false), "Отчёт обновлён");
    return;
  }
  if (event.target.id === "report-date") {
    setReportRange(event.target.value || formatDate(new Date()), event.target.value || formatDate(new Date()), "day");
    resetPagination("sales");
    run(() => loadReport(false), "Отчёт обновлён");
    return;
  }
  if (event.target.id === "top-from" || event.target.id === "top-to") {
    setTopRange(
      document.getElementById("top-from")?.value || state.topReportFrom,
      document.getElementById("top-to")?.value || state.topReportTo
    );
    run(() => loadTopReport(false), "Топ парфюмов обновлён");
    return;
  }
  if (event.target.id === "audit-date") {
    state.auditDateQuery = event.target.value || "";
    resetPagination("auditLog");
    render();
    return;
  }
  if (event.target.id === "sales-payment") {
    state.salesPaymentFilter = event.target.value || "ALL";
    resetPagination("sales");
    render();
    return;
  }
  if (event.target.id === "report-sales-payment") {
    state.reportSalesPayment = event.target.value || "ALL";
    resetPagination("reportSales");
    render();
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
      state.user = { id: auth.userId, fullName: auth.fullName, role: auth.role };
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
    const productId = form.dataset.id;
    run(async () => {
      const imageDataUrl = await readImageFile(data.get("imageFile")) || data.get("imageDataUrl") || null;
      const body = {
        brand: data.get("brand"),
        name: data.get("name"),
        volumeMl: Number(data.get("volumeMl") || 1),
        sku: data.get("sku"),
        purchasePrice: Math.max(1, Math.trunc(Number(data.get("purchasePrice") || 0))),
        salePrice: Math.max(1, Math.trunc(Number(data.get("salePrice") || 0))),
        stockQuantity: Number(data.get("stockQuantity")),
        minStockQuantity: Number(data.get("minStockQuantity")),
        maxSaleVolumeMl: Number(data.get("maxSaleVolumeMl")),
        imageDataUrl,
      };
      if (productId) await apiClient.patch(`/perfumes/${productId}`, body);
      else await apiClient.post("/perfumes", body);
      closeModal();
      await loadWorkspace();
      showToast(productId ? "Парфюм обновлён" : "Парфюм добавлен", "Склад обновлён");
    });
  }

  if (form.id === "bottle-form") {
    const bottleId = form.dataset.id;
    run(async () => {
      const imageDataUrl = await readImageFile(data.get("imageFile")) || data.get("imageDataUrl") || null;
      const body = {
        name: data.get("name"),
        volumeMl: Math.max(1, Math.trunc(Number(data.get("volumeMl") || 1))),
        sku: data.get("sku"),
        purchasePrice: Math.max(1, Math.trunc(Number(data.get("purchasePrice") || 0))),
        salePrice: Math.max(1, Math.trunc(Number(data.get("salePrice") || 0))),
        stockQuantity: Math.max(0, Math.trunc(Number(data.get("stockQuantity") || 0))),
        minStockQuantity: Math.max(0, Math.trunc(Number(data.get("minStockQuantity") || 0))),
        imageDataUrl,
      };
      if (bottleId) await apiClient.patch(`/bottles/${bottleId}`, body);
      else await apiClient.post("/bottles", body);
      closeModal();
      await loadWorkspace();
      showToast(bottleId ? "Флакончик обновлён" : "Флакончик добавлен", "Склад флакончиков обновлён");
    });
  }

  if (form.id === "bottle-stock-form") {
    const operation = data.get("operation");
    const amount = Math.max(1, Math.trunc(Number(data.get("amount") || 0)));
    const apiOperation = operation === "RECEIPT" ? "INCOME" : operation;
    const reason = operation === "WRITE_OFF" ? "Списание" : operation === "INVENTORY" ? "Инвентаризация" : "Приход";
    run(async () => {
      await apiClient.post(`/bottles/${form.dataset.id}/stock-adjustments`, { quantity: amount, operation: apiOperation });
      closeModal();
      await loadWorkspace();
      showToast("Остаток флакончиков обновлён", reason);
    });
  }

  if (form.id === "stock-form") {
    const operation = data.get("operation");
    const amount = Math.max(1, Math.trunc(Number(data.get("amount") || 0)));
    const currentStock = Number(form.dataset.currentStock || 0);
    const operationTitle = operation === "WRITE_OFF" ? "Списание" : operation === "INVENTORY" ? "Инвентаризация" : "Приход";
    const delta = operation === "WRITE_OFF" ? -amount : operation === "INVENTORY" ? amount - currentStock : amount;
    const reason = operation === "INVENTORY" ? `${operationTitle}: фактический остаток ${amount} мл` : `${operationTitle}: ${amount} мл`;
    run(async () => {
      await apiClient.post(`/perfumes/${form.dataset.id}/stock-adjustments`, { delta, reason });
      closeModal();
      await loadWorkspace();
      showToast("Остаток обновлён", `${operationTitle} сохранена`);
    });
  }

  if (form.id === "expense-form") {
    run(async () => {
      await apiClient.post("/expenses", {
        title: data.get("title"),
        category: data.get("category"),
        amount: Math.max(1, Math.trunc(Number(data.get("amount") || 0))),
        comment: data.get("comment")
      });
      closeModal();
      await loadWorkspace();
      showToast("Расход добавлен", "Он попадёт в отчёт дня");
    });
  }

  if (form.id === "sales-settings-form") {
    run(async () => {
      const settings = await apiClient.patch("/admin/settings/sales", {
        maxSaleDiscountPercent: Number(data.get("maxSaleDiscountPercent"))
      });
      state.settings = { ...state.settings, maxSaleDiscountPercent: Number(settings.maxSaleDiscountPercent || 0) };
      if (state.cartDiscountAmount > maxSaleDiscountAmount()) {
        state.cartDiscountAmount = maxSaleDiscountAmount();
      }
      render();
      showToast("Настройки сохранены", `Максимальная скидка: ${percent(maxSaleDiscountPercent())}`);
    });
  }

  if (form.id === "shift-form") {
    if (state.shiftRequestPending) {
      showToast("Операция уже выполняется", "Дождитесь завершения текущего действия с кассой.");
      return;
    }
    const open = form.dataset.open === "true";
    const submitButton = form.querySelector('button[type="submit"]');
    state.shiftRequestPending = true;
    if (submitButton) submitButton.disabled = true;
    run(async () => {
      try {
        if (open) {
          await apiClient.post(`/cash-shifts/${state.currentShift.id}/close`, { closingCash: Number(data.get("cash")), comment: data.get("comment") });
        } else {
          await apiClient.post("/cash-shifts/open", { openingCash: Number(data.get("cash")) });
        }
        closeModal();
        await loadWorkspace();
        showToast(open ? "Касса закрыта" : "Касса открыта", open ? "ADMIN получит Telegram-уведомление" : "Можно начинать продажи");
      } finally {
        state.shiftRequestPending = false;
      }
    });
  }
});

render();
loadWorkspace();
