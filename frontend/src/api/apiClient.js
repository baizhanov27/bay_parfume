const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';
const TOKEN_KEY = 'bay_access_token';
const REFRESH_TOKEN_KEY = 'bay_refresh_token';
const USER_KEY = 'bay_auth_user';

export class ApiError extends Error {
  constructor(message, status, payload) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.payload = payload;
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

async function refreshAccessToken() {
  const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
  if (!refreshToken) return false;

  const response = await fetch(`${API_BASE_URL}/auth/refresh`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken })
  });
  const payload = await parsePayload(response);
  if (!response.ok) {
    authStorage.clear();
    return false;
  }
  const data = payload?.data ?? payload;
  if (!data?.accessToken) {
    authStorage.clear();
    return false;
  }
  saveAuthPayload(data);
  return true;
}

function extractErrorMessage(payload, status) {
  if (!payload) return `API error ${status}`;
  if (typeof payload === 'string') return payload;
  if (payload.message) return payload.message;
  if (payload.error) return payload.error;
  if (payload.details && typeof payload.details === 'object') {
    const first = Object.entries(payload.details)[0];
    if (first) return `${first[0]}: ${first[1]}`;
  }
  return `API error ${status}`;
}

async function request(path, options = {}, retryOnUnauthorized = true) {
  const headers = {
    ...(options.body !== undefined ? { 'Content-Type': 'application/json' } : {}),
    ...authHeaders(),
    ...(options.headers || {})
  };

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers
  });

  const payload = await parsePayload(response);

  if (!response.ok) {
    if (response.status === 401 && retryOnUnauthorized && !path.startsWith('/auth/')) {
      const refreshed = await refreshAccessToken();
      if (refreshed) {
        return request(path, options, false);
      }
    }
    if (response.status === 401) {
      authStorage.clear();
    }
    const message = extractErrorMessage(payload, response.status);
    throw new ApiError(message, response.status, payload);
  }

  if (payload && typeof payload === 'object' && 'success' in payload) {
    if (!payload.success) {
      throw new ApiError(payload.message || 'Операция не выполнена', response.status, payload);
    }
    return payload.data ?? null;
  }

  return payload;
}

export const authStorage = {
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
  save: saveAuthPayload,
  clear: () => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  }
};

export const apiClient = {
  get: (path) => request(path),
  post: (path, body) => request(path, { method: 'POST', body: JSON.stringify(body ?? {}) }),
  patch: (path, body) => request(path, { method: 'PATCH', body: JSON.stringify(body ?? {}) }),
  delete: (path) => request(path, { method: 'DELETE' })
};
