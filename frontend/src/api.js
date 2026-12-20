import { API_BASE_URL } from './config/apiBase.js';

const base = API_BASE_URL;
const DEFAULT_TIMEOUT_MS = 25000;
const RETRY_DELAY_MS = 1000;
const MAX_RETRIES = 2;

function clearAuthOn401(status) {
  if (status !== 401) return;
  try {
    localStorage.removeItem('dp_token');
    localStorage.removeItem('dp_user');
  } catch { /* storage blocked */ }
  window.dispatchEvent(new Event('dp:logout'));
}

const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

async function request(path, { method = 'GET', body, token, timeoutMs = DEFAULT_TIMEOUT_MS, headers: extraHeaders = {}, rawBody } = {}) {
  let lastError;
  for (let attempt = 0; attempt <= MAX_RETRIES; attempt += 1) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
      const headers = { ...extraHeaders, ...(body !== undefined && !rawBody ? { 'Content-Type': 'application/json' } : {}), ...(token ? { Authorization: `Bearer ${token}` } : {}) };
      const response = await fetch(`${base}${path}`, {
        method,
        headers,
        signal: controller.signal,
        ...(body !== undefined ? { body: rawBody ? body : JSON.stringify(body) } : {}),
      });
      clearAuthOn401(response.status);
      const retryableStatus = response.status === 502 || response.status === 503 || response.status === 504;
      if (retryableStatus && attempt < MAX_RETRIES) {
        clearTimeout(timer);
        await wait(RETRY_DELAY_MS);
        continue;
      }
      const payload = await response.json().catch(() => ({}));
      if (!response.ok || payload.success === false) throw new Error(payload.message || `Request failed (${response.status})`);
      return payload.data;
    } catch (err) {
      clearTimeout(timer);
      const isAbort = err?.name === 'AbortError';
      const isNetwork = err instanceof TypeError || /Failed to fetch|NetworkError|Load failed/i.test(String(err?.message || ''));
      // Abort/timeout and network drops are retried; caller-cancelled requests are not.
      if ((isNetwork || (isAbort && attempt < MAX_RETRIES)) && attempt < MAX_RETRIES) {
        lastError = err;
        await wait(RETRY_DELAY_MS);
        continue;
      }
      if (isAbort) throw new Error('Request timed out. Check your connection and retry.');
      throw err;
    }
  }
  throw lastError || new Error('Request failed');
}

export async function api(path, options = {}) {
  return request(path, options);
}

export async function apiUpload(path, { file, token, signal, timeoutMs = 45000, fields } = {}) {
  // Multipart upload: field name may be overridden by caller, default is `image` (meal scan).
  const form = new FormData();
  form.append(fields?.__fileField || 'image', file);
  if (fields && typeof fields === 'object') {
    for (const [key, value] of Object.entries(fields)) {
      if (key === '__fileField') continue;
      if (value !== undefined && value !== null) form.append(key, String(value));
    }
  }
  return request(path, { method: 'POST', body: form, rawBody: true, token, timeoutMs, signal });
}
