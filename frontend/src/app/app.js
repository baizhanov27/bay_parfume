import { mixtureText } from '../features/sales/cart-item.js';
import { createReportResource, reportForRange } from "../features/reports/resource.js";
import { metricCard } from "../shared/ui/metric-card.js";
import { ownSales as salesForUser, shiftRevenue } from "../features/sales/summary.js";
import { stockAdjustment } from "../features/inventory/adjustment.js";
import { icon } from '../shared/ui/icons.js';
import { money, moneyOrDash, percent, stockMl, pieces, shiftDisplay, formatDateTime, formatAuditDate, formatTime, formatDate, addDays, setBusinessTimeZone, calendarRange, initials, escapeHtml } from '../shared/lib/formatters.js';
import { stockText, quantityUnit, unitPriceTitle, stockTagText, stockTagClass, clampVolumeMl, itemMaxVolume, mapPerfume, mapBottle } from '../features/inventory/catalog.js';
import { cartItemKey, cartLineDomKey, cartLineTotal, normalizePayment } from '../features/sales/cart-item.js';
import { createCheckout } from '../features/sales/checkout.js';
import { createCartModel } from '../features/sales/cart.js';
import { apiClient, authStorage } from '../api/apiClient.js';

const state = {
  adminCatalogStats: null,
  pageErrors: {},
  remotePages: {},
  profileSales: [], reportSales: [], reportExpenses: [], shiftTotal: 0,
  page: "cash",
  sidebarOpen: false,
  notificationsOpen: false,
  loading: false,
  shiftRequestPending: false,
  bootstrapped: false,
  error: "",
  user: authStorage.getUser(),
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
  registrationNotifications: [],
  registrationFilter: "PENDING",
  expenses: [],
  workers: [],
  auditLog: [],
  auditDateQuery: "",
  sales: [],
  report: null,
  reportDate: formatDate(new Date()),
  reportFrom: formatDate(new Date()),
  reportTo: formatDate(new Date()),
  reportMode: "analysis",
  reportDetail: "sales",
  reportPeriod: "day",
  topReportFrom: formatDate(new Date()),
  topReportTo: formatDate(new Date()),
  topReport: null,
  reportSalesQuery: "",
  reportSalesPayment: "ALL",
  salesQuery: "",
  profileSalesQuery: "",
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

const { maxSaleDiscountPercent, cartGrossTotal, maxSaleDiscountAmount, cartDiscountAmount, cartDiscountPercent, cartFinalTotal } = createCartModel(state);

function createIdempotencyKey() {
  const bytes = new Uint8Array(24);
  globalThis.crypto.getRandomValues(bytes);
  return Array.from(bytes, (value) => value.toString(16).padStart(2, "0")).join("");
}

const checkout = createCheckout({
  storage: localStorage,
  newKey: createIdempotencyKey,
  send: (payload, idempotencyKey) => apiClient.post("/sales", payload, { headers: { "Idempotency-Key": idempotencyKey } })
});
function pendingCheckout() { return state.user?.id != null ? checkout.pending(state.user.id) : null; }

const periodResource = createReportResource({ get: apiClient.get, sessionKey: authStorage.sessionKey, changed: () => render() });
const topResource = createReportResource({ get: apiClient.get, sessionKey: authStorage.sessionKey, changed: () => render() });
let reportSequence = 0;
let workspaceSequence = 0;
let adminSequence = 0;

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

function renderSearchInput(id, value, placeholder) {
  const hasValue = String(value ?? "").length > 0;
  return `${icon("search", 16)}<input id="${id}" value="${escapeHtml(value)}" placeholder="${placeholder}" autocomplete="off" inputmode="search" /><button type="button" class="search-clear" data-clear-search="${id}" aria-label="Очистить поле поиска" title="Очистить" ${hasValue ? "" : "hidden"}>${icon("x", 15)}</button>`;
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

function reportRange(type = "day", baseDate = state.reportDate || formatDate(new Date())) {
  return calendarRange(type, baseDate);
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

function renderProductVisual(item, options = {}) {
  const bottleClass = options.bottleClass || "";
  const visualClass = options.visualClass ? ` ${options.visualClass}` : "";
  const image = item?.imageDataUrl
    ? `<button type="button" class="product-photo-button" data-action="open-product-photo" data-kind="${item.kind || "PERFUME"}" data-id="${item.id}" aria-label="Открыть фото ${escapeHtml(item.name || "товара")}"><img class="product-photo" src="${escapeHtml(item.imageDataUrl)}" alt="${escapeHtml(item.name || "Фото товара")}"></button>`
    : `<div class="bottle ${bottleClass}" style="--bottle-color:${item?.bottle};--cap-color:${item?.cap}"></div>`;
  return `<div class="product-visual${visualClass}" style="--visual-bg:${item?.bg || "#eee8e3"}"><span class="stock-tag ${stockTagClass(item)}">${stockTagText(item)}</span>${image}${item?.hasImage && !item.imageDataUrl ? `<button class="btn btn-secondary btn-sm" data-action="open-product-photo" data-kind="${item.kind}" data-id="${item.id}">Открыть фото</button>` : ""}</div>`;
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
  if(state.remotePages[key]) {const p=state.remotePages[key];return {items,page:p.page+1,size:p.size,total:p.total,totalPages:Math.max(1,Math.ceil(p.total/p.size))};}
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
  if(state.pageErrors[key]) return `<p role="alert">${escapeHtml(state.pageErrors[key])}</p>`;
  total=state.remotePages[key]?.total ?? total;
  const config = paginationState(key);
  const size = Number(config.size || 10);
  const totalPages = Math.max(1, Math.ceil(total / size));
  const page = Math.min(Math.max(1, Number(config.page || 1)), totalPages);
  if (total <= Math.min(...pageSizeOptions)) return "";
  const from = total === 0 ? 0 : (page - 1) * size + 1;
  const to = Math.min(total, page * size);
  const pageButtons = paginationPageTokens(page, totalPages)
    .map((token) => token === "ellipsis"
      ? `<span class="pagination-ellipsis" aria-hidden="true">…</span>`
      : `<button class="pagination-page-btn ${token === page ? "active" : ""}" data-action="page-go" data-page-key="${key}" data-page="${token}" ${token === page ? 'aria-current="page"' : ""}>${token}</button>`)
    .join("");
  return `<div class="pagination-bar">
    <div class="pagination-info">${from}–${to} из ${total} ${label}</div>
    <div class="pagination-size"><span>Показывать</span>${pageSizeOptions.map((option) => `<button class="pagination-size-btn ${size === option ? "active" : ""}" data-action="page-size" data-page-key="${key}" data-page-size="${option}">${option}</button>`).join("")}</div>
    <div class="pagination-actions"><button class="btn btn-secondary btn-sm" data-action="page-prev" data-page-key="${key}" ${page <= 1 ? "disabled" : ""}>Назад</button><div class="pagination-pages" aria-label="Страницы">${pageButtons}</div><button class="btn btn-secondary btn-sm" data-action="page-next" data-page-key="${key}" ${page >= totalPages ? "disabled" : ""}>Вперёд</button></div>
  </div>`;
}

function paginationPageTokens(page, totalPages) {
  const maxButtons = globalThis.matchMedia?.("(max-width: 680px)").matches ? 3 : 9;
  if (totalPages <= maxButtons) {
    return Array.from({ length: totalPages }, (_, index) => index + 1);
  }
  const middleSlots = maxButtons - 2;
  let start = Math.max(2, page - Math.floor(middleSlots / 2));
  let end = Math.min(totalPages - 1, start + middleSlots - 1);
  start = Math.max(2, end - middleSlots + 1);
  return [
    1,
    ...(start > 2 ? ["ellipsis"] : []),
    ...Array.from({ length: end - start + 1 }, (_, index) => start + index),
    ...(end < totalPages - 1 ? ["ellipsis"] : []),
    totalPages,
  ];
}

function isAuthenticated() {
  return Boolean((authStorage.getToken() || authStorage.getRefreshToken()) && state.user);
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
  const stock = product?.kind === "BOTTLE" ? Number(product?.stock || 0) : Math.floor(Math.round(Number(product?.stock || 0) * 100) / 60);
  const maxSaleVolume = Number(product?.maxSaleVolumeMl || 5000);
  return stock > 0 && stock <= maxSaleVolume && maxVolume === stock;
}

function showPerfumeFinishedToast(product) {
  const available = itemMaxVolume(product);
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
    if (error.code === "STALE_SESSION") return null;
    const message = userMessage(error);
    if (!options.toastOnly) state.error = message;
    showToast(errorTitle(error), message);
    if (error.status === 401 && !authStorage.getToken() && !authStorage.getRefreshToken()) {
      logout(false);
    }
    return null;
  } finally {
    state.loading = false;
    render();
  }
}

const pageRequests = new Map();
async function loadPage(key) {
  const config = paginationState(key), session = authStorage.sessionKey();
  const ticket = (pageRequests.get(key) || 0) + 1; pageRequests.set(key, ticket);
  let resource = key, target = key, extra = {};
  if (key === 'cash' || key === 'inventory') {
    resource = key === 'cash' ? state.cashCatalogType : state.warehouseCatalogType;
    target = resource;
    extra = {q: key === 'cash' ? state.productQuery : state.inventoryQuery,
      status: key === 'cash' ? 'ACTIVE' : ({all:'ALL',low:'LOW',archived:'ARCHIVED'}[state.inventoryFilter] || 'ALL')};
  } else if (key === 'profileSales') {resource='sales';extra={mine:true,q:state.profileSalesQuery};}
  else if (key === 'reportSales') {resource='sales';extra={...currentReportRange(),q:state.reportSalesQuery,status:state.reportSalesPayment};}
  else if (key === 'reportExpenses') {resource='expenses';extra=currentReportRange();}
  else if (key === 'sales') extra={q:state.salesQuery,status:state.salesPaymentFilter};
  else if (key === 'requests') {resource='registrations';extra={status:state.registrationFilter};}
  else if (key === 'auditLog') {resource='audit';extra=state.auditDateQuery?{from:state.auditDateQuery,to:state.auditDateQuery}:{};}
  if (!['cash','inventory','sales','profileSales','reportSales','reportExpenses','requests','workers','expenses','auditLog'].includes(key)) return;
  const targetKey=`target:${target}`, targetTicket=(pageRequests.get(targetKey)||0)+1;
  pageRequests.set(targetKey,targetTicket);
  const params = new URLSearchParams({page:config.page-1,size:config.size,...extra});
  try {
    const page = await apiClient.get(`/workspace/${resource}?${params}`);
    if (resource === 'perfumes' || resource === 'bottles') {
      await Promise.all(page.items.filter(item => item.hasImage).map(async item => {
        item.imageDataUrl = await apiClient.get(`/workspace/${resource}/${item.id}/image`);
      }));
    }
    if(session!==authStorage.sessionKey() || pageRequests.get(key)!==ticket || pageRequests.get(targetKey)!==targetTicket) return;
    if(page.total && !page.items.length && config.page>1) {config.page=1;return loadPage(key);}
    state.pageErrors[key]="";
    state.remotePages[key]={...page,range:extra};
    if ((key==='cash' && state.page!=='cash') || (key==='inventory' && state.page!=='warehouse')) return;
    state[target]=page.items.map(resource==='perfumes'?mapPerfume:resource==='bottles'?mapBottle:item=>item);
  } catch(error) {
    if(session===authStorage.sessionKey() && pageRequests.get(key)===ticket && pageRequests.get(targetKey)===targetTicket) {delete state.remotePages[key];state[target]=[];state.pageErrors[key]=userMessage(error);}
    throw error;
  }
}
async function loadVisiblePage() {
  const key={cash:'cash',warehouse:'inventory',inventory:'inventory',profile:'profileSales',admin:'requests',requests:'requests',workers:'workers',expenses:'expenses',log:'auditLog'}[state.page];
  if(key) await loadPage(key);
}
let searchTimer;
function searchPage(key,id) {
  clearTimeout(searchTimer);
  searchTimer=setTimeout(async()=>{
    try {
      await loadPage(key);
      updateSearchResults(key, id);
    } catch (error) {
      if (error.code !== "STALE_SESSION") {
        updateSearchResults(key, id);
        showToast(errorTitle(error), userMessage(error));
      }
    }
  },250);
}

function updateSearchResults(key, inputId) {
  const input = document.getElementById(inputId);
  if (!input) return;

  const renderedPage = document.createElement("div");
  renderedPage.innerHTML = renderPage();

  if (key === "cash") {
    const current = document.querySelector(".products-grid");
    const next = renderedPage.querySelector(".products-grid");
    if (current && next) current.replaceWith(next);
    updatePagination("cash", renderedPage);
    return;
  }

  if (key === "inventory") {
    const current = document.querySelector(".inventory-grid, .inventory-table-wrap");
    const next = renderedPage.querySelector(".inventory-grid, .inventory-table-wrap");
    if (current && next) current.replaceWith(next);
    updatePagination("inventory", renderedPage);
    return;
  }

  const currentBody = input.closest(".table-filters")?.parentElement?.querySelector(".table-scroll tbody");
  const nextInput = renderedPage.querySelector(`#${inputId}`);
  const nextBody = nextInput?.closest(".table-filters")?.parentElement?.querySelector(".table-scroll tbody");
  if (currentBody && nextBody) currentBody.replaceWith(nextBody);
  const pageKey = key === "profileSales" ? "profileSales" : key === "reportSales" ? "reportSales" : "sales";
  updatePagination(pageKey, renderedPage, inputId);
}

function updatePagination(key, renderedPage, inputId) {
  const currentInput = inputId ? document.getElementById(inputId) : null;
  const nextInput = inputId ? renderedPage.querySelector(`#${inputId}`) : null;
  const currentScope = currentInput?.closest(".table-filters")?.parentElement;
  const nextScope = nextInput?.closest(".table-filters")?.parentElement;
  const current = currentScope?.querySelector(".pagination-bar") || document.querySelector(`.pagination-bar [data-page-key="${key}"]`)?.closest(".pagination-bar");
  const next = nextScope?.querySelector(".pagination-bar") || renderedPage.querySelector(`.pagination-bar [data-page-key="${key}"]`)?.closest(".pagination-bar");
  if (current && next) current.replaceWith(next);
  else if (current) current.remove();
  else if (next) {
    const anchor = inputId
      ? document.getElementById(inputId)?.closest(".table-filters")?.parentElement
      : key === "cash"
        ? document.querySelector(".products-grid")
        : document.querySelector(".inventory-grid, .inventory-table-wrap");
    anchor?.after(next);
  }
}

async function loadWorkspace(options = {}) {
  if (!isAuthenticated()) { state.bootstrapped = true; render(); return; }
  const request = ++workspaceSequence, session = authStorage.sessionKey();
  const current = () => request === workspaceSequence && session === authStorage.sessionKey();
  state.loading = true; render();
  const optionalErrors = [];
  const optional = async (path, fallback) => {
    try { return await apiClient.get(path); }
    catch (error) { if (error.status === 401 || error.code === 'STALE_SESSION') throw error; optionalErrors.push(error); return fallback; }
  };
  try {
    const currentUser = await apiClient.get('/auth/me');
    const settings = await apiClient.get('/settings/sales');
    if (!current()) return;
    state.user = currentUser; authStorage.saveUser(currentUser);
    setBusinessTimeZone(settings.businessTimeZone);
    if (!state.bootstrapped) {
      const today = formatDate(new Date());
      state.reportDate = state.reportFrom = state.reportTo = state.topReportFrom = state.topReportTo = today;
    }
    const shift = await optional('/cash-shifts/current', null);
    if (!current()) return;
    state.currentShift = shift;
    await Promise.all([loadVisiblePage(), loadPage('sales'), loadPage('profileSales')]);
    const summary = shift?.id ? await apiClient.get(`/workspace/sales?size=1&shiftId=${shift.id}`) : null;
    if (!current()) return;
    state.shiftTotal=Number(summary?.totals?.revenue || 0);
    state.settings = { ...settings, maxSaleDiscountPercent: Number(settings.maxSaleDiscountPercent) };
    state.cartDiscountAmount = Math.min(state.cartDiscountAmount, maxSaleDiscountAmount());
    if (isAdmin()) {
      await loadAdminData(false).catch(error => { optionalErrors.push(error); });
      if (!current()) return;
      await loadReport(false);
    }
    if (!current()) return;
    state.error = optionalErrors.length ? userMessage(optionalErrors[0], 'Часть данных не загружена') : '';
    if (options.manual && optionalErrors.length) showToast('Данные обновлены частично', state.error);
  } catch (error) {
    if (error.status === 401 && !authStorage.getToken() && !authStorage.getRefreshToken()) logout(false);
    else if (current()) state.error = userMessage(error, 'Не удалось загрузить данные');
    if (options.throwOnError && current()) throw error;
  } finally {
    if (current()) { state.loading = false; state.bootstrapped = true; render(); }
  }
}

async function loadAdminData(shouldRender = true) {
  if (!isAdmin()) return;
  const session = authStorage.sessionKey(), request = ++adminSequence;
  state.adminCatalogStats=null;
  await Promise.all(['requests','workers','auditLog','expenses'].map(loadPage));
  const pending=await apiClient.get('/workspace/registrations?status=PENDING&size=20');
  if (session !== authStorage.sessionKey() || request !== adminSequence) return;
  state.registrationNotifications=pending.items;
  const [all,low]=await Promise.all([apiClient.get('/workspace/perfumes?size=1'),apiClient.get('/workspace/perfumes?size=1&status=LOW')]);
  if(session===authStorage.sessionKey() && request===adminSequence) state.adminCatalogStats={all:all.total,low:low.total};
  if (shouldRender) render();
}

async function loadTopReport() {
  if (!isAdmin()) return;
  const range = currentTopRange();
  await topResource.load(range, `/reports/period?from=${range.from}&to=${range.to}`);
}

async function loadReport(shouldRender = true) {
  if (!isAdmin()) return;
  const request = ++reportSequence, session = authStorage.sessionKey();
  const range = currentReportRange();
  state.shiftReport = null;
  state.shiftReportError = '';
  const period = periodResource.load(range, `/reports/period?from=${range.from}&to=${range.to}`);
  const top = loadTopReport();
  try {
    const shift = await apiClient.get('/cash-shifts/current');
    const report = shift?.id ? await apiClient.get(`/reports/cash-shifts/${shift.id}`) : null;
    if (request === reportSequence && session === authStorage.sessionKey()) {
      state.currentShift = shift;
      state.shiftReport = report;
    }
  } catch (error) {
    if (request === reportSequence && session === authStorage.sessionKey()) state.shiftReportError = userMessage(error);
  }
  await Promise.all([period, top, loadPage('reportSales'), loadPage('reportExpenses')]);
  if (shouldRender && session === authStorage.sessionKey()) render();
}

function resetSessionData() {
  workspaceSequence++; reportSequence++; adminSequence++;
  state.adminCatalogStats=null;state.pageErrors={};state.remotePages={}; state.profileSales=[];state.reportSales=[];state.reportExpenses=[];state.shiftTotal=0;
  state.loading = false;
  periodResource.reset(); topResource.reset();
  for (const key of ['perfumes','bottles','sales','expenses','requests','workers','auditLog','registrationNotifications','cart']) state[key] = [];
  state.report = state.periodReport = state.topReport = state.shiftReport = state.currentShift = null;
}

window.addEventListener('storage', (event) => {
  if (event.key === 'bay_auth_session' || event.key === 'bay_auth_user' || event.key === null) {
    const stored = authStorage.getUser();
    if (stored?.id !== state.user?.id || event.key === 'bay_auth_session' || event.key === null) {
      resetSessionData(); state.user = stored; render();
      if (isAuthenticated()) loadWorkspace();
    }
  }
});

function logout(show = true) {
  resetSessionData();
  const refreshToken = authStorage.getRefreshToken();
  if (refreshToken) {
    apiClient.post("/auth/logout", { refreshToken }).catch(() => {});
  }
  authStorage.clear();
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
          <div class="brand-mark">BAY</div>
          <div class="brand-copy"><strong>BAY Parfume</strong></div>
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
      <label>Новый пароль<input class="input" name="password" type="password" minlength="8" required placeholder="От 8 символов, до 72 байт UTF-8"></label>
      <label>Повторите пароль<input class="input" name="passwordRepeat" type="password" minlength="8" required placeholder="Повтор пароля"></label>
      <button class="btn btn-primary" type="submit" ${state.loading ? "disabled" : ""}>${icon("check", 15)} Сохранить пароль</button>
    </form>
  `;
}

function renderSidebar() {
  const mainNav = [
    ["cash", "cash", "Касса"],
    ["warehouse", "warehouse", "Склад"],
    ...(isAdmin() ? [["admin", "admin", "Админка", visibleRegistrationNotifications().length]] : []),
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
      <div class="brand"><div class="brand-mark">BAY</div><div class="brand-copy"><strong>BAY Parfume</strong></div></div>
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
      <div class="breadcrumb"><small>${section}</small><strong>${title}</strong><span class="mobile-date-chip">${icon("calendar", 12)} ${today}</span></div>
      <div class="topbar-actions">
        <div class="date-chip">${icon("calendar", 14)} ${today}</div>
        <button class="icon-btn" data-action="refresh" aria-label="Обновить">${icon("refreshCw", 17)}</button>
        <button class="icon-btn" data-action="notifications" aria-label="Уведомления">${icon("bell", 17)}${visibleRegistrationNotifications().length ? '<span class="notification-dot"></span>' : ""}</button>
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
  const filtered = catalogItems.filter((item) =>
    item.status === "ACTIVE",
  );
  const productPage = paginate("cash", filtered);
  const shiftOpen = Boolean(state.currentShift?.id && state.currentShift.status === "OPEN");
  const shiftSalesAmount = state.shiftTotal;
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
  const unavailable = itemMaxVolume(p) < 1 || p.status !== "ACTIVE";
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
  const pending = pendingCheckout();
  if (pending) return `<aside class="cart-panel"><h2>Незавершённая продажа</h2>
    <p>Сумма: ${money(pending.payload.expectedTotal)}. Повторная проверка использует тот же чек.</p>
    <p>До получения результата не проводите этот чек заново.</p>
    <button class="btn btn-primary" data-action="checkout" ${checkout.busy ? "disabled" : ""}>${checkout.busy ? "Проверяем…" : "Проверить результат продажи"}</button></aside>`;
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
  const itemType = item.kind === "BOTTLE" ? "Флакончик" : "Парфюм";
  return `
    <div class="cart-item cart-item-${item.kind === "BOTTLE" ? "bottle" : "perfume"}">
      <div class="cart-thumb" style="--thumb-bg:${item.bg}">${renderThumb(item)}</div>
      <div class="cart-item-copy"><div class="cart-item-heading"><span class="cart-item-type">${itemType}</span><button type="button" class="cart-remove-btn" data-action="remove-from-cart" data-key="${escapeHtml(key)}" aria-label="Удалить ${escapeHtml(item.name)} из чека">${icon("trash", 16)} Удалить</button></div><strong>${escapeHtml(item.name)}</strong><span>${escapeHtml(item.brand)} · ${money(item.price)} ${unitPriceTitle(item)}</span>${item.kind !== "BOTTLE" ? `<span class="mixture-recipe" data-mixture-key="${escapeHtml(key)}">${mixtureText(item.qty)}</span>` : ""}<div class="cart-line-total"><span>Сумма товара</span><strong data-line-total-key="${escapeHtml(key)}">${money(cartLineTotal(item))}</strong></div></div>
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
  document.querySelectorAll('[data-mixture-key]').forEach(element => {
    const item = state.cart.find(cartItem => cartItemKey(cartItem) === element.dataset.mixtureKey);
    if (item) element.textContent = mixtureText(item.qty);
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
  const filtered = items.filter((item) => {
    const matchFilter = state.inventoryFilter === "all"
      || (state.inventoryFilter === "low" && item.status === "ACTIVE" && item.stock <= item.minStock)
      || (state.inventoryFilter === "archived" && item.status === "ARCHIVED");
    return matchFilter;
  });
  const lowCount = items.filter((item) => item.status === "ACTIVE" && item.stock <= item.minStock).length;
  const archiveCount = items.filter((item) => item.status === "ARCHIVED").length;
  const inventoryPage = paginate("inventory", filtered);
  const title = isBottleStock ? "Склад флакончиков" : "Склад парфюмов";
  const subtitle = isBottleStock ? "Флакончики учитываются в штуках и продаются вместе с парфюмом." : "Остаток — масло в мл. Продажа: 60% масла и 40% парфюмерной воды.";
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
      <button class="filter-chip ${state.inventoryFilter === "all" ? "active" : ""}" data-inventory-filter="all">${icon("grid", 14)} Все</button>
      <button class="filter-chip ${state.inventoryFilter === "low" ? "active warning" : "warning"}" data-inventory-filter="low">${icon("alert", 14)} Низкий остаток</button>
      <button class="filter-chip ${state.inventoryFilter === "archived" ? "active muted" : "muted"}" data-inventory-filter="archived">${icon("lock", 14)} Архив</button>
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
      ${metricCard("Заявки", state.remotePages.requests?.total ?? "—", state.registrationFilter === "ALL" ? "все статусы" : state.registrationFilter, "telegram")}
      ${metricCard("Парфюмов на складе", state.adminCatalogStats?.all ?? "—", "карточек", "warehouse")}
      ${metricCard("Низкий остаток", state.adminCatalogStats?.low ?? "—", "нужна проверка", "alert")}
      ${metricCard("Сотрудников", state.remotePages.workers?.total ?? "—", "ADMIN/TRADER", "users")}
    </div>
    <section class="panel registration-panel">
      <div class="panel-head"><h2>Заявки на регистрацию</h2><p>Здесь ADMIN подтверждает или отклоняет заявки пользователей.</p></div>
      <div class="filter-pills">${filters.map(([value, label]) => `<button class="filter-pill ${state.registrationFilter === value ? "active" : ""}" data-registration-filter="${value}">${label}</button>`).join("")}</div>
      <div class="request-list">${paginate("requests", state.requests).items.map(renderRequest).join("") || renderEmptySearch("Нет заявок", "Для выбранного статуса заявок нет.")}</div>${renderPagination("requests", state.requests.length, "заявок")}
    </section>`;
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
  const report = reportForRange(periodResource, range);
  const salesCount = report?.salesCount ?? 0;
  const revenue = report?.revenue ?? 0;
  const expenses = report?.expenses ?? 0;
  const profit = report?.profit ?? 0;
  return `
    <section class="panel report-range-panel">
      <div class="panel-head"><div><h2>Анализ периода</h2><p>${escapeHtml(reportRangeLabel(range))}</p></div></div>
      <div class="report-range-form report-range-form-two">
        <label>Дата начала<input class="input" id="report-from" type="date" value="${escapeHtml(range.from)}"></label>
        <label>Дата конца<input class="input" id="report-to" type="date" value="${escapeHtml(range.to)}"></label>
      </div>
    </section>
    ${!report ? `<p role="status">${escapeHtml(periodResource.state.loading ? "Загрузка отчёта…" : periodResource.state.error || "Отчёт не загружен")}</p>` : `<div class="dashboard-grid">
      ${metricCard("Продаж", salesCount, "открыть список", "receipt", { action: "report-detail", detail: "sales" })}
      ${metricCard("Выручка", money(revenue), "за выбранный период", "cash")}
      ${metricCard("Расходы", money(expenses), "открыть список", "expense", { action: "report-detail", detail: "expenses" })}
      ${metricCard("Прибыль", money(profit), "после себестоимости и расходов", "arrowUp")}
    </div>
    ${renderReportDetailPanel()}
    ${renderPeriodAnalytics(report, range)}`} `;
}

function renderTopPerfumesPanel() {
  const range = currentTopRange();
  const report = reportForRange(topResource, range);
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
    ${!report ? `<p role="status">${escapeHtml(topResource.state.loading ? "Загрузка отчёта…" : topResource.state.error || "Отчёт не загружен")}</p>` : `<div class="table-scroll"><table><thead><tr><th>№</th><th>Парфюм</th><th>Продано</th><th>Выручка</th></tr></thead><tbody>${rows || `<tr><td colspan="4">За выбранный период продаж нет</td></tr>`}</tbody></table></div>${renderPagination("topPerfumes", topItems.length, "позиций")}`}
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
  const differenceHint = shiftClosed ? "ожидается − факт" : "появится после закрытия";
  if (!shiftReport && state.shiftReportError) return `<p role="alert">${escapeHtml(state.shiftReportError)}</p>`;
  if (!shiftReport) {
    return `<section class="panel"><div class="empty-state"><strong>Нет данных по смене</strong><p>Откройте или закройте кассовую смену, чтобы увидеть отчёт.</p></div></section>`;
  }
  return `<section class="panel"><div class="panel-head shift-report-head"><h2>${shiftTitle} №${shiftNumber}</h2><p class="seller-badge">Продавец: <strong>${escapeHtml(shiftSeller)}</strong></p></div><div class="dashboard-grid compact-grid">${metricCard("Продажи смены", money(shiftReport.revenue), `${shiftReport.salesCount || 0} операций`, "receipt")}${metricCard("Парфюм", stockMl(shiftReport.soldItems), "продано в мл", "warehouse")}${metricCard("Флакончики", pieces(shiftReport.soldBottles || 0), "продано шт", "package")}${metricCard("Расходы из кассы", money(shiftReport.expenses), "за смену", "expense")}${metricCard("Ожидаемый общий остаток", money(shiftReport.expectedCash), "все способы оплаты", "cash")}${metricCard("Начальная сумма кассы", money(shiftReport.openingCash), "при открытии смены", "cash")}${metricCard("Фактически в кассе", moneyOrDash(shiftReport.closingCash), actualCashHint, "lock")}${metricCard("Разница", moneyOrDash(shiftReport.difference), differenceHint, "alert")}</div></section>`;
}

function renderReportDetailPanel() {
  if (!state.reportDetail) return "";
  const range = currentReportRange();
  if (state.reportDetail === "expenses") {
    const loaded=state.remotePages.reportExpenses?.range;
    const expenses = loaded?.from===range.from && loaded?.to===range.to ? state.reportExpenses : [];
    const page = paginate("reportExpenses", expenses);
    const rows = page.items.map((expense) => `<tr><td>${escapeHtml(expense.title || "Расход")}</td><td>${escapeHtml(expense.category || "—")}</td><td>${money(expense.amount)}</td><td>${escapeHtml(expense.comment || "—")}</td><td>${formatDateTime(expense.createdAt)}</td></tr>`).join("");
    return `<section class="panel report-detail-panel"><div class="panel-head"><h2>Расходы за период</h2><p>${escapeHtml(reportRangeLabel(range))}</p></div><div class="table-scroll"><table><thead><tr><th>Название</th><th>Категория</th><th>Сумма</th><th>Комментарий</th><th>Время</th></tr></thead><tbody>${rows || `<tr><td colspan="5">Расходов за выбранный период нет</td></tr>`}</tbody></table></div>${renderPagination("reportExpenses", expenses.length, "расходов")}</section>`;
  }
  const query = state.reportSalesQuery.trim().toLowerCase();
  const payment = state.reportSalesPayment || "ALL";
  const loaded=state.remotePages.reportSales?.range;
  const sales = loaded?.from===range.from && loaded?.to===range.to ? state.reportSales : [];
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
      <h3>Динамика по дням</h3>${renderDailyDynamicsChart(breakdown)}
    </div>
  </section>`;
}

function renderDailyDynamicsChart(days) {
  if (!days.length) {
    return renderEmptySearch("Нет данных для графика", "Выберите период, в котором были продажи.");
  }
  const width = Math.max(760, days.length * 48);
  const height = 300;
  const left = 52;
  const right = 52;
  const top = 24;
  const bottom = 46;
  const plotWidth = width - left - right;
  const plotHeight = height - top - bottom;
  const maxSales = Math.max(1, ...days.map((day) => Number(day.salesCount || 0)));
  const maxVolume = Math.max(1, ...days.map((day) => Number(day.soldItems || 0)));
  const x = (index) => left + (days.length === 1 ? plotWidth / 2 : index * plotWidth / (days.length - 1));
  const y = (value, max) => top + plotHeight - (Number(value || 0) / max) * plotHeight;
  const salesPoints = days.map((day, index) => `${x(index)},${y(day.salesCount, maxSales)}`).join(" ");
  const volumePoints = days.map((day, index) => `${x(index)},${y(day.soldItems, maxVolume)}`).join(" ");
  const grid = Array.from({ length: 5 }, (_, index) => {
    const gridY = top + index * plotHeight / 4;
    const salesLabel = Math.round(maxSales * (4 - index) / 4);
    const volumeLabel = Math.round(maxVolume * (4 - index) / 4);
    return `<line x1="${left}" y1="${gridY}" x2="${width - right}" y2="${gridY}" class="daily-chart-grid"/><text x="${left - 10}" y="${gridY + 4}" text-anchor="end">${salesLabel}</text><text x="${width - right + 10}" y="${gridY + 4}" text-anchor="start">${volumeLabel}</text>`;
  }).join("");
  const labelEvery = Math.max(1, Math.ceil(days.length / 8));
  const labels = days.map((day, index) => index % labelEvery === 0 || index === days.length - 1
    ? `<text x="${x(index)}" y="${height - 18}" text-anchor="middle">${escapeHtml(String(day.date || "").slice(5))}</text>`
    : "").join("");
  const points = days.map((day, index) => `
    <circle cx="${x(index)}" cy="${y(day.salesCount, maxSales)}" r="4" class="daily-chart-point sales"><title>${escapeHtml(day.date)}: ${day.salesCount || 0} продаж</title></circle>
    <circle cx="${x(index)}" cy="${y(day.soldItems, maxVolume)}" r="4" class="daily-chart-point volume"><title>${escapeHtml(day.date)}: ${stockMl(day.soldItems)}</title></circle>`).join("");
  return `<div class="daily-chart-card">
    <div class="daily-chart-legend"><span class="sales">Продажи <small>левая шкала</small></span><span class="volume">Объём, мл <small>правая шкала</small></span></div>
    <div class="daily-chart-scroll"><svg class="daily-chart" viewBox="0 0 ${width} ${height}" style="min-width:${width}px" role="img" aria-label="График количества продаж и проданного объёма по дням">${grid}<polyline points="${salesPoints}" class="daily-chart-line sales"/><polyline points="${volumePoints}" class="daily-chart-line volume"/>${points}${labels}</svg></div>
  </div>`;
}

function renderSalesFilters(scope = "recent") {
  const inputId = scope === "report" ? "report-sales-search" : "sales-search";
  const selectId = scope === "report" ? "report-sales-payment" : "sales-payment";
  const query = scope === "report" ? state.reportSalesQuery : state.salesQuery;
  const payment = scope === "report" ? state.reportSalesPayment : state.salesPaymentFilter;
  return `<div class="table-filters"><label class="searchbar table-search">${renderSearchInput(inputId, query, "Поиск по номеру продажи или продавцу...")}</label><label class="table-filter-select"><span>Оплата</span><select class="input" id="${selectId}"><option value="ALL" ${payment === "ALL" ? "selected" : ""}>Все способы</option><option value="CASH" ${payment === "CASH" ? "selected" : ""}>Наличные</option><option value="CARD" ${payment === "CARD" ? "selected" : ""}>Карта</option><option value="TRANSFER" ${payment === "TRANSFER" ? "selected" : ""}>Перевод</option><option value="MIXED" ${payment === "MIXED" ? "selected" : ""}>Смешанная оплата</option></select></label></div>`;
}

function filteredSalesList() { return state.sales; }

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
  return `<article class="worker-card"><div class="worker-top"><div class="worker-avatar">${initials(worker.fullName)}</div><div class="worker-copy"><strong>${escapeHtml(worker.fullName)}</strong><span>${worker.role} · ${escapeHtml(worker.email)}</span></div><span class="status ${active ? "" : "neutral"}">${statusTitle(worker.status)}</span></div><div class="worker-stats"><div class="worker-stat"><span>Телефон</span><strong>${escapeHtml(worker.phone || "—")}</strong></div><div class="worker-stat"><span>Роль</span><strong>${worker.role}</strong></div></div><div style="display:flex;gap:7px;margin-top:13px;flex-wrap:wrap">${worker.status === "PENDING_PASSWORD" ? `<button class="btn btn-secondary btn-sm" data-action="reissue-password" data-id="${worker.id}">Повторить ссылку</button>` : ""}<button class="btn btn-secondary btn-sm" data-action="change-worker-role" data-id="${worker.id}">${icon("users", 12)} Сменить роль</button><button class="btn ${active ? "btn-danger" : "btn-primary"} btn-sm" data-action="toggle-worker" data-id="${worker.id}" data-status="${active ? "DISABLED" : "ACTIVE"}">${icon(active ? "lock" : "unlock", 12)} ${active ? "Отключить" : "Включить"}</button></div></article>`;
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
        <div class="panel-head"><h2>Скидки продаж</h2></div>
        <label>Максимальная скидка, %<input class="input" name="maxSaleDiscountPercent" type="number" min="0" max="100" step="0.01" value="${maxSaleDiscountPercent()}" required></label>
        <div class="modal-foot settings-actions"><button class="btn btn-primary" type="submit">${icon("check", 14)} Сохранить настройки</button></div>
      </form>
    </section>
    `;
}

function renderProfile() {
  const ownSales = salesForUser(state.profileSales, state.user?.id);
  const total = Number(state.remotePages.profileSales?.totals?.revenue || 0);
  const volume = Number(state.remotePages.profileSales?.totals?.soldItems || 0);
  const bottles = Number(state.remotePages.profileSales?.totals?.soldBottles || 0);
  const query = state.profileSalesQuery.trim().toLowerCase();
  const filteredOwnSales = ownSales;
  const page = paginate("profileSales", filteredOwnSales);
  const rows = page.items.map((sale) => {
    const shift = sale.shiftDailyNumber ? `№${sale.shiftDailyNumber}` : `#${sale.shiftId}`;
    return `<tr class="clickable-row" data-action="sale-detail" data-id="${sale.id}" tabindex="0"><td><strong>${formatAuditDate(sale.createdAt)}</strong><br><span class="table-muted">${formatTime(sale.createdAt)}</span></td><td><strong>${shift}</strong></td><td>${paymentMethodTitle(sale.paymentMethod)}</td><td>${money(sale.totalAmount)}</td><td>${stockMl(saleVolumeMl(sale))}<br><span class="table-muted">${pieces(saleBottleCount(sale))}</span></td></tr>`;
  }).join("");
  return `<div class="page-head"><div><h1 class="page-title">Личный кабинет</h1><p class="page-subtitle">Данные текущей сессии и ваши продажи.</p></div></div>
    <section class="panel profile-panel"><div class="profile-hero"><div class="avatar xl">${initials(state.user?.fullName)}</div><div><h2>${escapeHtml(state.user?.fullName || "Пользователь")}</h2><p>${roleTitle(state.user?.role)}</p></div></div><button class="btn btn-danger" data-action="logout">${icon("logout", 14)} Выйти из системы</button></section>
    <section class="panel"><div class="panel-head"><div><h2>Мои продажи</h2><p>Показаны только продажи текущего пользователя.</p></div></div><div class="dashboard-grid compact-grid">${metricCard("Моих продаж", state.remotePages.profileSales?.totals?.salesCount || 0, "операций", "receipt")}${metricCard("Сумма", money(total), "личная выручка", "cash")}${metricCard("Парфюм", stockMl(volume), "продано в мл", "warehouse")}${metricCard("Флакончики", pieces(bottles), "продано шт", "package")}</div><div class="table-filters profile-sales-filters"><label class="searchbar table-search">${renderSearchInput("profile-sales-search", state.profileSalesQuery, "Поиск по номеру продажи...")}</label></div><div class="table-scroll"><table><thead><tr><th>Дата</th><th>Смена</th><th>Оплата</th><th>Сумма</th><th>Товары</th></tr></thead><tbody>${rows || `<tr><td colspan="5">${query ? "Продажи по запросу не найдены" : "У вас пока нет продаж"}</td></tr>`}</tbody></table></div>${renderPagination("profileSales", filteredOwnSales.length, "продаж")}</section>`;
}

function renderNotifications() {
  const notifications = visibleRegistrationNotifications();
  const items = notifications.length
    ? notifications.map((request) => `<div class="notification-item unread"><span class="notification-icon">${icon("telegram", 16)}</span><div class="notification-copy"><strong>Новая заявка</strong><p>${escapeHtml(request.fullName)} · ${escapeHtml(request.requestedRole)}</p><small>${formatDateTime(request.createdAt)}</small></div><button class="notification-dismiss" data-action="dismiss-notification" data-id="${request.id}" aria-label="Закрыть уведомление">${icon("x", 14)}</button></div>`).join("")
    : `<div class="notification-empty"><span>${icon("check", 18)}</span><div><strong>Нет новых уведомлений</strong><p>Активных заявок сейчас нет.</p></div></div>`;
  return `<aside class="notifications-panel"><div class="notifications-head"><strong>Уведомления</strong><button class="btn btn-ghost btn-sm" data-action="read-all">Закрыть</button></div><div class="notifications-list">${items}</div>${notifications.length ? `<div class="notifications-foot"><button class="btn btn-secondary btn-sm" data-action="clear-notifications">${icon("trash", 13)} Очистить уведомления</button></div>` : ""}</aside>`;
}

function dismissedNotificationIds() {
  try {
    const key = `bay-dismissed-registration-notifications:${state.user?.id || "anonymous"}`;
    return new Set(JSON.parse(globalThis.localStorage?.getItem(key) || "[]").map(Number));
  } catch {
    return new Set();
  }
}

function visibleRegistrationNotifications() {
  const dismissed = dismissedNotificationIds();
  return state.registrationNotifications.filter((request) => !dismissed.has(Number(request.id)));
}

function dismissRegistrationNotifications(ids) {
  try {
    const dismissed = dismissedNotificationIds();
    ids.forEach((id) => dismissed.add(Number(id)));
    const key = `bay-dismissed-registration-notifications:${state.user?.id || "anonymous"}`;
    globalThis.localStorage?.setItem(key, JSON.stringify([...dismissed]));
  } catch {
    showToast("Не удалось сохранить уведомления", "Хранилище браузера недоступно");
  }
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
    minStockQuantity: Number(bottle.minStock || 0),
    imageDataUrl,
  };
}

function findCatalogItem(kind, id) {
  const catalog = kind === "BOTTLE" ? state.bottles : state.perfumes;
  return catalog.find((item) => item.id === Number(id));
}

async function showProductPhoto(kind, id) {
  const item = findCatalogItem(kind, id);
  if (!item) return;
  const session=authStorage.sessionKey();
  const imageDataUrl=await apiClient.get(`/workspace/${kind === "BOTTLE" ? "bottles" : "perfumes"}/${id}/image`);
  if(!imageDataUrl || session!==authStorage.sessionKey()) return;
  showModal(`
    <div class="modal-head"><div><h2>Фото товара</h2><p>${escapeHtml(item.name)} · ${escapeHtml(item.sku)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
    <div class="modal-body image-preview"><img src="${escapeHtml(imageDataUrl)}" alt="${escapeHtml(item.name)}"></div>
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
        await apiClient.patch(`/bottles/${id}/image`, { imageDataUrl });
      } else {
        await apiClient.patch(`/perfumes/${id}/image`, { imageDataUrl });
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

function validateCheckoutCart() {
  if (!state.currentShift?.id || state.currentShift.status !== "OPEN" || !state.cart.length) {
    showToast("Продажу нельзя провести", "Откройте смену и добавьте товары в чек");
    return false;
  }
  const invalidItem = state.cart.find((item) => item.qty < 1 || item.qty > itemMaxVolume(item));
  if (invalidItem) {
    showToast("Проверьте объём", `${invalidItem.name}: доступно максимум ${invalidItem.kind === "BOTTLE" ? pieces(itemMaxVolume(invalidItem)) : stockMl(itemMaxVolume(invalidItem))}`);
    return false;
  }
  return true;
}

function showMixedPaymentModal() {
  if (!validateCheckoutCart()) return;
  const total = cartFinalTotal();
  showModal(`
    <form id="mixed-payment-form" data-total="${total}">
      <div class="modal-head"><div><h2>Смешанная оплата</h2><p>Укажите, как покупатель оплатил итоговую сумму.</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body mixed-payment-body">
        <div class="mixed-payment-total"><span>К оплате</span><strong>${money(total)}</strong></div>
        <div class="mixed-payment-fields">
          <label>Наличными, сом<input class="input" id="mixed-cash-amount" name="cashAmount" type="number" min="0.01" max="${total}" step="0.01" inputmode="decimal" required autofocus></label>
          <label>Безналично, сом<input class="input" id="mixed-noncash-amount" name="nonCashAmount" type="number" min="0.01" max="${total}" step="0.01" inputmode="decimal" required></label>
        </div>
        <div id="mixed-payment-check" class="mixed-payment-check">Введите обе части оплаты. Их сумма должна быть ${money(total)}.</div>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button type="submit" class="btn btn-primary">${icon("check", 14)} Подтвердить оплату</button></div>
    </form>
  `, "sm");
}

async function submitSale(paymentAllocation = {}) {
  if (checkout.busy) return;
  const owner = state.user?.id;
  let completedSaleId;
  const existing = pendingCheckout();
  if (!existing && !validateCheckoutCart()) return;
  const payload = existing?.payload || {
    shiftId: state.currentShift.id,
    paymentMethod: state.payment,
    discountAmount: cartDiscountAmount(),
    expectedTotal: Math.round(cartFinalTotal() * 100) / 100,
    ...paymentAllocation,
    items: state.cart.map((item) => item.kind === "BOTTLE"
      ? { itemType: "BOTTLE", bottleId: item.id, quantity: item.qty }
      : { itemType: "PERFUME", perfumeId: item.id, quantity: item.qty })
  };
  try {
    const result = checkout.submit(owner, payload);
    closeModal();
    render();
    const response = await result;
    if (!response || state.user?.id !== owner) return;
    state.cart = [];
    state.cartDiscountAmount = 0;
    showToast("Продажа проведена", `${money(response.totalAmount)} · остаток обновлён`);
    await loadWorkspace();
    completedSaleId = response.id;
  } catch (error) {
    if (error.code === "SALE_PRICE_CHANGED" && state.user?.id === owner) {
      await loadWorkspace();
      state.cart = state.cart.map(item => {
        const latest = findCatalogItem(item.kind, item.id);
        return latest ? { ...item, ...latest, qty: item.qty } : item;
      });
    }
    throw error;
  } finally {
    render();
  }
  if (completedSaleId && state.user?.id === owner) await showSaleDetail(completedSaleId);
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
        <td><span class="cart-item-type ${item.itemType === "BOTTLE" ? "bottle" : ""}">${item.itemType === "BOTTLE" ? "Флакончик" : "Парфюм"}</span><strong>${escapeHtml(item.name || "Товар")}</strong><br><span>${escapeHtml(item.brand || "—")} · ${escapeHtml(item.sku || "SKU не найден")}</span>${item.itemType !== "BOTTLE" && item.oilMl != null ? `<br><span class="mixture-recipe">${mixtureText(item.quantity, item.oilMl, item.waterMl)}</span>` : ""}</td>
        <td>${new Intl.NumberFormat("ru-RU").format(Number(item.quantity || 0))} ${item.unitLabel || "мл"}</td>
        <td>${money(item.unitPrice)} / ${item.unitLabel || "мл"}</td>
        <td>${money(item.lineTotal)}</td>
      </tr>`).join("");

    showModal(`
      <div class="modal-head"><div><h2>Детали продажи</h2><p>${sale.shiftDailyNumber ? `Смена №${sale.shiftDailyNumber}` : `Смена #${sale.shiftId}`} · ${escapeHtml(sale.traderFullName || `Продавец #${sale.traderId || "—"}`)} · ${paymentMethodTitle(sale.paymentMethod)} · ${formatDateTime(sale.createdAt)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body">
        ${sale.paymentMethod === "MIXED" ? `<div class="feedback feedback-info mixed-payment-detail">Смешанная оплата: наличными ${money(sale.cashAmount)}, безналично ${money(sale.nonCashAmount)}</div>` : ""}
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
    <div class="modal-body product-detail">${renderProductVisual(p, { visualClass: "detail-visual" })}<div class="detail-info"><span class="product-brand">${escapeHtml(p.brand)}</span><h3>${escapeHtml(p.name)}</h3><p>${escapeHtml(p.notes)}</p><div class="inventory-specs"><span>Цена за 1 мл</span><strong>${money(p.price)}</strong><span>Закупочная цена за 1 мл масла</span><strong>${money(p.cost)}</strong><span>Остаток масла</span><strong>${stockMl(p.stock)}</strong><span>Можно продать смеси</span><strong>${stockMl(itemMaxVolume(p))}</strong><span>Мин. остаток</span><strong>${stockMl(p.minStock)}</strong><span>Макс. продажа за раз</span><strong>${stockMl(p.maxSaleVolumeMl)}</strong><span>Статус</span><strong><span class="status inventory-status ${p.status === "ACTIVE" ? "active" : "archived"}">${statusTitle(p.status)}</span></strong></div></div></div>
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
        <label>Закупочная цена за 1 мл<input class="input" name="purchasePrice" type="number" min="1" max="999999999999.99" step="0.01" required value="${product?.cost || 0}"></label>
        <label>Цена за 1 мл<input class="input" name="salePrice" type="number" min="1" max="999999999999.99" step="0.01" required value="${product?.price || 0}"></label>
        <label>Остаток масла, мл<input class="input" name="stockQuantity" type="number" min="0" step="1" required ${product ? "disabled title='Для изменения используйте складскую операцию'" : ""} value="${product?.stock || 0}"></label>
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
        <label>Закупочная цена за 1 шт<input class="input" name="purchasePrice" type="number" min="1" max="999999999999.99" step="0.01" required value="${bottle?.cost || 1}"></label>
        <label>Цена за 1 шт<input class="input" name="salePrice" type="number" min="1" max="999999999999.99" step="0.01" required value="${bottle?.price || 1}"></label>
        <label>Фактический остаток, шт<input class="input" name="stockQuantity" type="number" min="0" step="1" required ${bottle ? "disabled title='Для изменения используйте складскую операцию'" : ""} value="${bottle?.stock || 0}"></label>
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
    <form id="bottle-stock-form" data-id="${bottle.id}" data-version="${bottle.version}">
      <div class="modal-head"><div><h2>Остаток флакончиков</h2><p>${escapeHtml(bottle.name)} · сейчас ${pieces(bottle.stock)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid">
        <label>Операция<select class="input" name="operation" required><option value="RECEIPT">Приход</option><option value="WRITE_OFF">Списание</option><option value="INVENTORY">Инвентаризация</option></select></label>
        <label>Количество, шт<input class="input" name="amount" type="number" min="0" step="1" required placeholder="0 допустим для инвентаризации"></label>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} Обновить остаток</button></div>
    </form>
  `, "sm");
}

function showStockForm(product) {
  if (!product) return;
  showModal(`
    <form id="stock-form" data-id="${product.id}" data-version="${product.version}">
      <div class="modal-head"><div><h2>Корректировка остатка</h2><p>${escapeHtml(product.name)} · сейчас ${stockMl(product.stock)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body form-grid">
        <label>Операция<select class="input" name="operation" required><option value="RECEIPT">Приход</option><option value="WRITE_OFF">Списание</option><option value="INVENTORY">Инвентаризация</option></select></label>
        <label>Количество масла, мл<input class="input" name="amount" type="number" min="0" step="0.01" required placeholder="0 допустим для инвентаризации"></label>
      </div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} Обновить остаток</button></div>
    </form>
  `, "sm");
}

async function showStockMovements(id, page = 0) {
  const product = state.perfumes.find((p) => p.id === id);
  if (!product) return;

  showModal(`
    <div class="modal-head"><div><h2>История склада</h2><p>${escapeHtml(product.name)} · ${escapeHtml(product.sku)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
    <div class="modal-body"><div class="feedback feedback-info">${icon("clock", 16)} Загружаем историю склада…</div></div>
  `, "lg");

  try {
    const history = await apiClient.get(`/perfumes/${id}/stock-movements?page=${page}&size=20`);
    const movements=history.items;
    showModal(`
      <div class="modal-head"><div><h2>История склада</h2><p>${escapeHtml(product.name)} · ${escapeHtml(product.sku)}</p></div><button type="button" class="icon-btn" data-action="close-modal">${icon("x", 16)}</button></div>
      <div class="modal-body">
        <div class="table-scroll"><table><thead><tr><th>Дата</th><th>Изменение</th><th>Источник</th><th>Причина</th><th>Кто сделал</th></tr></thead><tbody>${(movements || []).map((m) => `<tr><td>${formatDateTime(m.createdAt)}</td><td><strong class="movement-delta ${Number(m.delta) < 0 ? "negative" : "positive"}">${Number(m.delta) > 0 ? "+" : ""}${stockMl(m.delta)}</strong></td><td>${escapeHtml(stockSourceTitle(m.sourceType, m.sourceId))}</td><td>${escapeHtml(stockReasonTitle(m.reason))}</td><td>${escapeHtml(userTitle(m.createdByUserId))}</td></tr>`).join("") || `<tr><td colspan="5">Движений склада пока нет</td></tr>`}</tbody></table></div>
      </div>
      <div class="modal-foot"><span>${page*20+1}–${page*20+movements.length} из ${history.total}</span><button class="btn btn-secondary" data-action="stock-history-page" data-id="${id}" data-history-page="${page-1}" ${page===0?"disabled":""}>Назад</button><button class="btn btn-secondary" data-action="stock-history-page" data-id="${id}" data-history-page="${page+1}" ${(page+1)*20>=history.total?"disabled":""}>Вперёд</button><button type="button" class="btn btn-secondary" data-action="close-modal">Закрыть</button></div>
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
      <div class="modal-body form-grid"><label>Название<input class="input" name="title" required placeholder="Например: Аренда"></label><label>Категория<select class="input" name="category" required><option value="Аренда">Аренда</option><option value="Упаковка">Упаковка</option><option value="Доставка">Доставка</option><option value="Другое">Другое</option></select></label><label>Сумма<input class="input" name="amount" type="number" min="1" max="999999999999.99" step="0.01" required></label><label>Источник средств<select class="input" name="cashShiftId" required><option value="" disabled selected>Выберите источник</option><option value="external">Вне кассы</option>${state.currentShift?.status === "OPEN" ? `<option value="${state.currentShift.id}">Касса смены №${state.currentShift.dailyShiftNumber}</option>` : ""}</select></label><label>Комментарий<input class="input" name="comment" placeholder="Детали расхода"></label></div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn btn-primary" type="submit">${icon("check", 14)} Сохранить</button></div>
    </form>
  `, "lg");
}

async function loadShiftBalance(shiftId, element) {
  const session = authStorage.sessionKey();
  try {
    const balance = await apiClient.get(`/cash-shifts/${shiftId}/balance`);
    if (!element.isConnected || session !== authStorage.sessionKey()) return;
    element.innerHTML = `<span>Остаток в кассе по данным приложения</span>
      <strong class="shift-balance-total">${money(balance.balance)}</strong>
      <dl><div><dt>Начальная сумма</dt><dd>${money(balance.openingAmount)}</dd></div>
      <div><dt>Продажи · все оплаты</dt><dd>+ ${money(balance.sales)}</dd></div>
      <div><dt>Расходы из кассы</dt><dd>− ${money(balance.expenses)}</dd></div></dl>`;
  } catch {
    if (element.isConnected && session === authStorage.sessionKey()) {
      element.textContent = 'Не удалось загрузить остаток. Откройте окно ещё раз для повторной проверки.';
    }
  }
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
      <div class="modal-body form-grid">${open ? `<div class="shift-balance" id="shift-balance" role="status">Загружаем остаток в кассе…</div>` : ""}<label>${open ? "Фактическая общая сумма (наличные, карта, перевод)" : "Общая сумма на старте"}<input class="input" name="cash" type="number" min="0" step="0.01" required value="0"></label>${open ? `<label>Комментарий<input class="input" name="comment" placeholder="Комментарий к закрытию"></label>` : ""}</div>
      <div class="modal-foot"><button type="button" class="btn btn-secondary" data-action="close-modal">Отмена</button><button class="btn ${open ? "btn-danger" : "btn-primary"}" type="submit" ${state.shiftRequestPending ? "disabled" : ""}>${icon(open ? "lock" : "unlock", 14)} ${open ? "Закрыть" : "Открыть"}</button></div>
    </form>
  `, "sm");
  if (open) loadShiftBalance(state.currentShift.id, document.getElementById('shift-balance'));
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
  if (itemMaxVolume(product) < 1) {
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
  const clearSearchButton = event.target.closest("[data-clear-search]");
  if (clearSearchButton) {
    const input = document.getElementById(clearSearchButton.dataset.clearSearch);
    if (!input) return;
    input.value = "";
    input.focus({ preventScroll: true });
    input.dispatchEvent(new Event("input", { bubbles: true }));
    return;
  }

  const pageButton = event.target.closest("[data-page]");
  if (pageButton && !pageButton.dataset.action && isAuthenticated()) {
    state.page = pageButton.dataset.page;
    run(loadVisiblePage);
    state.sidebarOpen = false;
    state.notificationsOpen = false;
    window.scrollTo({ top: 0, behavior: "smooth" });
    render();
    return;
  }

  const paymentButton = event.target.closest("[data-payment]");
  if (paymentButton) {
    if (pendingCheckout()) return;
    state.payment = normalizePayment(paymentButton.dataset.payment);
    render();
    return;
  }

  const filterButton = event.target.closest("[data-inventory-filter]");
  if (filterButton) {
    state.inventoryFilter = filterButton.dataset.inventoryFilter;
    resetPagination("inventory");
    run(() => loadPage("inventory"));
    return;
  }

  const warehouseCatalogButton = event.target.closest("[data-warehouse-catalog]");
  if (warehouseCatalogButton) {
    state.warehouseCatalogType = warehouseCatalogButton.dataset.warehouseCatalog || "perfumes";
    state.inventoryFilter = "all";
    resetPagination("inventory");
    run(() => loadPage("inventory"));
    return;
  }

  const cashCatalogButton = event.target.closest("[data-cash-catalog]");
  if (cashCatalogButton) {
    state.cashCatalogType = cashCatalogButton.dataset.cashCatalog || "perfumes";
    resetPagination("cash");
    run(() => loadPage("cash"));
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
    run(() => loadPage(key));
    return;
  }
  if (action === "page-prev" || action === "page-next") {
    const key = actionEl.dataset.pageKey;
    const config = paginationState(key);
    config.page += action === "page-next" ? 1 : -1;
    run(() => loadPage(key));
    return;
  }
  if (action === "page-go") {
    const key = actionEl.dataset.pageKey;
    paginationState(key).page = Math.max(1, Number(actionEl.dataset.page || 1));
    run(() => loadPage(key));
    return;
  }

  if (action === "report-detail") {
    state.reportDetail = actionEl.dataset.detail || "sales";
    resetPagination("reportSales");
    resetPagination("reportExpenses");
    run(() => loadPage(state.reportDetail === "expenses" ? "reportExpenses" : "reportSales"));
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
    run(() => loadPage("auditLog"));
    return;
  }

  if (pendingCheckout() && ["add-to-cart", "modal-add-to-cart", "decrease-qty", "increase-qty", "remove-from-cart"].includes(action)) {
    showToast("Дождитесь результата продажи", "Незавершённый чек сохранён для повторной проверки");
    return;
  }
  switch (action) {
    case "toggle-sidebar": state.sidebarOpen = !state.sidebarOpen; render(); break;
    case "close-sidebar": state.sidebarOpen = false; render(); break;
    case "notifications": state.notificationsOpen = !state.notificationsOpen; render(); break;
    case "read-all": state.notificationsOpen = false; render(); break;
    case "dismiss-notification":
      dismissRegistrationNotifications([id]);
      render();
      break;
    case "clear-notifications":
      dismissRegistrationNotifications(visibleRegistrationNotifications().map((request) => request.id));
      render();
      break;
    case "refresh": run(async () => { await loadWorkspace({ manual: true }); }, "Данные обновлены", { toastOnly: true }); break;
    case "refresh-admin": run(() => loadAdminData(false), "Админ-данные обновлены"); break;
    case "refresh-report": run(() => loadReport(false), "Отчёт обновлён"); break;
    case "add-to-cart":
    case "modal-add-to-cart":
      closeModal();
      addToCart(id, actionEl.dataset.kind || "PERFUME");
      break;
    case "remove-from-cart": {
      state.cart = state.cart.filter(item => cartItemKey(item) !== actionEl.dataset.key);
      state.cartDiscountAmount = cartDiscountAmount();
      renderPreservingScroll();
      break;
    }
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
    case "checkout":
      if (pendingCheckout()) run(() => submitSale());
      else if (state.payment === "MIXED") showMixedPaymentModal();
      else run(() => submitSale());
      break;
    case "toggle-shift": showShiftModal(); break;
    case "sale-detail": showSaleDetail(id); break;
    case "open-product-photo": run(() => showProductPhoto(actionEl.dataset.kind || "PERFUME", id)); break;
    case "replace-product-photo": chooseAndUploadPhoto("PERFUME", id); break;
    case "replace-bottle-photo": chooseAndUploadPhoto("BOTTLE", id); break;
    case "product-detail": actionEl.dataset.kind === "BOTTLE" ? showBottleDetail(id) : showProductDetail(id); break;
    case "add-product": showProductForm(); break;
    case "add-bottle": showBottleForm(); break;
    case "edit-product": showProductForm(state.perfumes.find((p) => p.id === id)); break;
    case "edit-bottle": showBottleForm(state.bottles.find((b) => b.id === id)); break;
    case "adjust-stock": showStockForm(state.perfumes.find((p) => p.id === id)); break;
    case "adjust-bottle-stock": showBottleStockForm(state.bottles.find((b) => b.id === id)); break;
    case "stock-history-page": showStockMovements(id,Number(actionEl.dataset.historyPage)); break;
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
    case "reissue-password": run(async () => {await apiClient.post(`/admin/workers/${id}/password-setup`,{});showToast("Новая ссылка поставлена в очередь");}); break;
    case "toggle-worker": run(async () => { await apiClient.patch(`/admin/workers/${id}/status`, { status: actionEl.dataset.status, reason: activeStatusReason(actionEl.dataset.status) }); await loadAdminData(false); showToast("Статус сотрудника обновлён"); }); break;
    case "logout": logout(); break;
    case "close-modal": closeModal(); break;
  }
});

document.addEventListener("pointerdown", (event) => {
  if (event.target.closest("[data-clear-search]")) event.preventDefault();
});

document.addEventListener("input", (event) => {
  if (event.target.matches(".search-field input, .searchbar.table-search input")) {
    const clearButton = event.target.parentElement?.querySelector("[data-clear-search]");
    if (clearButton) clearButton.hidden = event.target.value.length === 0;
  }

  if (event.target.id === "product-search") {
    state.productQuery = event.target.value;
    resetPagination("cash");
    searchPage("cash", "product-search");
    return;
  }
  if (event.target.id === "inventory-search") {
    state.inventoryQuery = event.target.value;
    resetPagination("inventory");
    searchPage("inventory", "inventory-search");
    return;
  }
  if (event.target.id === "sales-search") {
    state.salesQuery = event.target.value;
    resetPagination("sales");
    searchPage("sales", "sales-search");
    return;
  }
  if (event.target.id === "profile-sales-search") {
    state.profileSalesQuery = event.target.value;
    resetPagination("profileSales");
    searchPage("profileSales", "profile-sales-search");
    return;
  }
  if (event.target.id === "mixed-cash-amount" || event.target.id === "mixed-noncash-amount") {
    const form = event.target.form;
    const cashAmount = Number(form?.elements.cashAmount?.value || 0);
    const nonCashAmount = Number(form?.elements.nonCashAmount?.value || 0);
    const total = Number(form?.dataset.total || 0);
    const check = document.getElementById("mixed-payment-check");
    const entered = cashAmount + nonCashAmount;
    if (check) {
      const matches = Math.round(entered * 100) === Math.round(total * 100) && cashAmount > 0 && nonCashAmount > 0;
      check.className = `mixed-payment-check ${matches ? "valid" : "invalid"}`;
      check.textContent = matches
        ? `Сумма совпадает: ${money(entered)}.`
        : `Введено ${money(entered)} из ${money(total)}.`;
    }
    return;
  }
  if (event.target.id === "report-sales-search") {
    state.reportSalesQuery = event.target.value;
    resetPagination("reportSales");
    searchPage("reportSales", "report-sales-search");
    return;
  }
  if (event.target.id === "cart-discount") {
    if (pendingCheckout()) return;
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
    if (pendingCheckout()) return;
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
    run(() => loadPage("auditLog"));
    return;
  }
  if (event.target.id === "sales-payment") {
    state.salesPaymentFilter = event.target.value || "ALL";
    resetPagination("sales");
    run(() => loadPage("sales"));
    return;
  }
  if (event.target.id === "report-sales-payment") {
    state.reportSalesPayment = event.target.value || "ALL";
    resetPagination("reportSales");
    run(() => loadPage("reportSales"));
  }
});

document.addEventListener("submit", (event) => {
  event.preventDefault();
  const form = event.target;
  const data = new FormData(form);

  if (form.id === "mixed-payment-form") {
    const cashAmount = Number(data.get("cashAmount"));
    const nonCashAmount = Number(data.get("nonCashAmount"));
    const total = Number(form.dataset.total || 0);
    if (cashAmount <= 0 || nonCashAmount <= 0 || Math.round((cashAmount + nonCashAmount) * 100) !== Math.round(total * 100)) {
      const check = document.getElementById("mixed-payment-check");
      if (check) {
        check.className = "mixed-payment-check invalid";
        check.textContent = `Наличная и безналичная части должны быть больше нуля и вместе составлять ${money(total)}.`;
      }
      return;
    }
    run(() => submitSale({ cashAmount, nonCashAmount }));
    return;
  }

  if (form.id === "login-form") {
    run(async () => {
      const auth = await apiClient.post("/auth/login", { email: data.get("email"), password: data.get("password") });
      authStorage.save(auth);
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
        purchasePrice: Number(data.get("purchasePrice")),
        salePrice: Number(data.get("salePrice")),
        ...(!productId ? { stockQuantity: Number(data.get("stockQuantity")) } : {}),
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
        purchasePrice: Number(data.get("purchasePrice")),
        salePrice: Number(data.get("salePrice")),
        ...(!bottleId ? { stockQuantity: Math.max(0, Math.trunc(Number(data.get("stockQuantity") || 0))) } : {}),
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

  if (form.id === "bottle-stock-form" || form.id === "stock-form") {
    run(async () => {
      const payload = stockAdjustment(data.get("operation"), data.get("amount"), Number(form.dataset.version), undefined, form.id === "stock-form");
      const resource = form.id === "bottle-stock-form" ? "bottles" : "perfumes";
      try {
        await apiClient.post(`/${resource}/${form.dataset.id}/stock-adjustments`, payload);
      } catch (error) {
        if (error.code === "STOCK_VERSION_CONFLICT") {
          closeModal();
          await loadWorkspace();
        }
        throw error;
      }
      closeModal();
      await loadWorkspace();
      showToast("Остаток обновлён", "Складская операция сохранена");
    });
  }

  if (form.id === "expense-form") {
    run(async () => {
      await apiClient.post("/expenses", {
        title: data.get("title"),
        category: data.get("category"),
        amount: Number(data.get("amount")),
        comment: data.get("comment"),
        fundingSource: data.get("cashShiftId") !== "external" ? "CASH_SHIFT" : "EXTERNAL",
        cashShiftId: data.get("cashShiftId") !== "external" ? Number(data.get("cashShiftId")) : null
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
