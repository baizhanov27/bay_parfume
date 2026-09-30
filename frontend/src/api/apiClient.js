const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';
const TOKEN_KEY = 'bay_access_token';
const REFRESH_TOKEN_KEY = 'bay_refresh_token';
const USER_KEY = 'bay_auth_user';
const SESSION_KEY = 'bay_auth_session';
const NO_REFRESH = new Set(['/auth/login', '/auth/refresh', '/auth/logout', '/auth/password/setup', '/auth/password/setup/verify']);

export class ApiError extends Error {
  constructor(message, status, payload, path) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.payload = payload;
    this.path = path;
    this.code = payload?.code || null;
  }
}

function authHeaders() {
  const token = localStorage.getItem(TOKEN_KEY);
  return token ? { Authorization: `Bearer ${token}` } : {};
}

async function parsePayload(response) {
  const text = await response.text();
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

function saveAuthPayload(authResponse) {
  localStorage.setItem(TOKEN_KEY, authResponse.accessToken);
  if (authResponse.refreshToken) {
    localStorage.setItem(REFRESH_TOKEN_KEY, authResponse.refreshToken);
  }
  localStorage.setItem(USER_KEY, JSON.stringify({
    id: authResponse.userId,
    fullName: authResponse.fullName,
    role: authResponse.role
  }));
}

let refreshInFlight = null;
let authGeneration = 0;

async function refreshAccessToken(rejectedAuthorization) {
  const refreshSession = authStorage.sessionKey();
  if (refreshInFlight?.session === refreshSession) return refreshInFlight.promise;
  const originalRefreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
  const generation = authGeneration;
  if (!originalRefreshToken) return false;
  const refresh = async () => {
    if (generation !== authGeneration || refreshSession !== authStorage.sessionKey()) return false;
    // A different tab can finish rotation between the 401 check and acquiring this lock.
    const currentAccessToken=localStorage.getItem(TOKEN_KEY);
    if(currentAccessToken && rejectedAuthorization !== `Bearer ${currentAccessToken}`) return true;
    const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
    if (refreshToken !== originalRefreshToken) return Boolean(refreshToken);
    let response;
    try {
      response = await fetch(`${API_BASE_URL}/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken })
      });
    } catch {
      throw new ApiError('Не удалось обновить сессию. Проверьте соединение.', 0, null, '/auth/refresh');
    }
    const payload = await parsePayload(response);
    if (generation !== authGeneration || localStorage.getItem(REFRESH_TOKEN_KEY) !== refreshToken) return false;
    if (!response.ok) {
      if (response.status === 401 || response.status === 403) authStorage.clear();
      throw new ApiError(extractErrorMessage(payload, response.status, '/auth/refresh'), response.status, payload, '/auth/refresh');
    }
    const data = payload?.data ?? payload;
    if (!data?.accessToken || !data?.refreshToken) {
      throw new ApiError('Некорректный ответ обновления сессии.', 502, null, '/auth/refresh');
    }
    saveAuthPayload(data);
    return true;
  };
  // Serialize rotation between tabs where Web Locks are available (HTTPS).
  const pending = { session: refreshSession };
  pending.promise = (globalThis.navigator?.locks
    ? navigator.locks.request('bay-auth-refresh', refresh)
    : refresh()).finally(() => { if (refreshInFlight === pending) refreshInFlight = null; });
  refreshInFlight = pending;
  return pending.promise;
}

const FIELD_LABELS = {
  email: 'Email',
  password: 'Пароль',
  passwordWithinByteLimit: 'Пароль',
  brand: 'Бренд',
  name: 'Название',
  sku: 'SKU',
  purchasePrice: 'Закупочная цена',
  salePrice: 'Цена за 1 мл',
  stockQuantity: 'Остаток',
  minStockQuantity: 'Минимальный остаток',
  maxSaleVolumeMl: 'Максимальная продажа за раз',
  maxSaleDiscountPercent: 'Максимальная скидка',
  discountPercent: 'Скидка',
  discountAmount: 'Скидка',
  quantity: 'Объём продажи',
  closingCash: 'Фактическая сумма в кассе',
  openingCash: 'Сумма на старте',
};

function fieldLabel(field) {
  return FIELD_LABELS[field] || field;
}

function fallbackMessage(status, path = '') {
  if (status === 400) return 'Проверьте введённые данные и попробуйте ещё раз.';
  if (status === 401) return 'Сессия истекла. Войдите в систему заново.';
  if (status === 403) {
    if (path === '/cash-shifts/open') return 'Не удалось открыть кассу. Проверьте, что вы вошли как ADMIN или TRADER, и попробуйте ещё раз.';
    if (path.includes('/cash-shifts/') && path.endsWith('/close')) return 'Эту кассовую смену может закрыть только продавец, который её открыл, или ADMIN.';
    if (path.includes('/cash-shifts/')) return 'Нет доступа к выбранной кассовой смене.';
    if (path.includes('/admin/') || path.includes('/reports') || path.includes('/expenses') || path.includes('/audit-log')) return 'Этот раздел доступен только ADMIN.';
    return 'Недостаточно прав для этого действия.';
  }
  if (status === 404) return 'Данные не найдены. Обновите страницу и попробуйте снова.';
  if (status === 409) {
    if (path === '/cash-shifts/open') return 'Касса уже открыта. Сначала закройте текущую смену, затем открывайте новую.';
    if (path.includes('/cash-shifts/') && path.endsWith('/close')) return 'Кассовая смена уже закрыта или сейчас закрывается. Обновите страницу.';
    return 'Действие нельзя выполнить из-за текущего состояния данных.';
  }
  if (status === 429) return 'Слишком много запросов. Подождите немного и повторите действие.';
  if (status >= 500) return 'Не удалось выполнить действие. Проверьте подключение и попробуйте позже.';
  return 'Операция не выполнена. Попробуйте ещё раз.';
}

function extractErrorMessage(payload, status, path = '') {
  const fallback = fallbackMessage(status, path);
  if (!payload) return fallback;
  if (typeof payload === 'string') {
    return /^API error \d+$/i.test(payload.trim()) ? fallback : payload;
  }
  if (payload.details && typeof payload.details === 'object') {
    const entries = Object.entries(payload.details).filter(([, value]) => value !== null && value !== undefined && String(value).trim());
    if (entries.length) {
      return entries.map(([field, value]) => `${fieldLabel(field)}: ${value}`).join('; ');
    }
  }
  const message = payload.message || payload.error;
  if (!message || /^API error \d+$/i.test(String(message).trim())) return fallback;
  return message;
}

async function request(path, options = {}, retryOnUnauthorized = true) {
  const generation = authGeneration;
  const session = authStorage.sessionKey();
  const headers = {
    ...(options.body !== undefined ? { 'Content-Type': 'application/json' } : {}),
    ...authHeaders(),
    ...(options.headers || {})
  };

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers
    });
  } catch {
    throw new ApiError('Не удалось связаться с системой. Проверьте интернет или попробуйте позже.', 0, null, path);
  }

  const payload = await parsePayload(response);
  if (session !== authStorage.sessionKey()) {
    throw new ApiError('Сессия изменилась', 0, { code: 'STALE_SESSION' }, path);
  }

  if (!response.ok) {
    if (response.status === 401 && generation !== authGeneration) {
      throw new ApiError(fallbackMessage(401, path), 401, payload, path);
    }
    if (response.status === 401 && retryOnUnauthorized && !NO_REFRESH.has(path.split('?')[0])) {
      const currentToken = localStorage.getItem(TOKEN_KEY);
      const refreshed = currentToken && headers.Authorization !== `Bearer ${currentToken}`
        ? true : await refreshAccessToken(headers.Authorization);
      if (session !== authStorage.sessionKey()) throw new ApiError('Сессия изменилась', 0, { code: 'STALE_SESSION' }, path);
      if (refreshed) {
        return request(path, options, false);
      }
    }
    if (response.status === 401 && generation === authGeneration && !NO_REFRESH.has(path.split('?')[0])) {
      authStorage.clear();
    }
    const message = extractErrorMessage(payload, response.status, path);
    throw new ApiError(message, response.status, payload, path);
  }

  if (payload && typeof payload === 'object' && 'success' in payload) {
    if (!payload.success) {
      throw new ApiError(extractErrorMessage(payload, response.status, path), response.status, payload, path);
    }
    return payload.data ?? null;
  }

  return payload;
}

export const authStorage = {
  sessionKey: () => `${authGeneration}:${localStorage.getItem(SESSION_KEY) || authStorage.getUser()?.id || ''}`,
  saveUser: (user) => localStorage.setItem(USER_KEY, JSON.stringify(user)),
  getToken: () => localStorage.getItem(TOKEN_KEY),
  getRefreshToken: () => localStorage.getItem(REFRESH_TOKEN_KEY),
  getUser: () => {
    const raw = localStorage.getItem(USER_KEY);
    if (!raw) return null;
    try {
      return JSON.parse(raw);
    } catch {
      localStorage.removeItem(USER_KEY);
      return null;
    }
  },
  save: (payload) => { authGeneration += 1; localStorage.setItem(SESSION_KEY, `${Date.now()}:${Math.random()}`); saveAuthPayload(payload); },
  clear: () => {
    authGeneration += 1;
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    localStorage.removeItem(SESSION_KEY);
  }
};

export const apiClient = {
  get: (path) => request(path),
  post: (path, body, options = {}) => request(path, { method: 'POST', body: JSON.stringify(body ?? {}), ...options }),
  patch: (path, body) => request(path, { method: 'PATCH', body: JSON.stringify(body ?? {}) }),
  delete: (path) => request(path, { method: 'DELETE' })
};
