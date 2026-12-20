// Shared API client with JWT auth, 25s timeout, automatic retry, 401 logout, and sanitized error tracking
import { API_BASE_URL } from '../config/apiBase.js';

const BASE = API_BASE_URL;
const DEFAULT_TIMEOUT_MS = 25000;
const RETRY_DELAY_MS = 1000;
const MAX_RETRIES = 2;
const RETRYABLE_STATUS = new Set([502, 503, 504]);

let lastApiError = null;

export function getLastApiError() {
  return lastApiError;
}

export function clearLastApiError() {
  lastApiError = null;
}

function recordError(path, status, message) {
  const safePath = String(path || '').split('?')[0];
  const safeMsg = String(message || 'Unknown error').slice(0, 140);
  lastApiError = `${status || 'NET'} ${safePath}: ${safeMsg}`;
}

function getToken() {
  try {
    return localStorage.getItem('dp_token') || '';
  } catch {
    return '';
  }
}

function clearStaleAuth() {
  try {
    localStorage.removeItem('dp_token');
    localStorage.removeItem('dp_user');
  } catch { /* storage blocked */ }
  window.dispatchEvent(new Event('dp:logout'));
}

const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

function isNetworkError(err) {
  return err instanceof TypeError || /Failed to fetch|NetworkError|Load failed|fetch failed/i.test(String(err?.message || ''));
}

function waitWithAbort(ms, signal) {
  return new Promise((resolve, reject) => {
    if (signal?.aborted) { reject(Object.assign(new Error('Aborted'), { name: 'AbortError' })); return; }
    const timer = setTimeout(resolve, ms);
    signal?.addEventListener('abort', () => { clearTimeout(timer); reject(Object.assign(new Error('Aborted'), { name: 'AbortError' })); }, { once: true });
  });
}

async function runWithRetry(attemptFn, signal) {
  let lastError;
  for (let attempt = 0; attempt <= MAX_RETRIES; attempt += 1) {
    try {
      return await attemptFn(attempt);
    } catch (err) {
      lastError = err;
      const retryable = err?.retryable === true || (isNetworkError(err) && !err?.callerAborted);
      if (!retryable || attempt >= MAX_RETRIES) throw err;
      try {
        await waitWithAbort(RETRY_DELAY_MS, signal);
      } catch {
        throw err;
      }
    }
  }
  throw lastError;
}

function makeTimeoutController(timeoutMs, signal) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  if (signal) {
    if (signal.aborted) controller.abort();
    else signal.addEventListener('abort', () => controller.abort(), { once: true });
  }
  return { controller, clear: () => clearTimeout(timer) };
}

export async function api(path, { method = 'GET', body, token, signal, timeoutMs = DEFAULT_TIMEOUT_MS } = {}) {
  const tok = token ?? getToken();
  const headers = {
    'Content-Type': 'application/json',
    ...(tok ? { Authorization: `Bearer ${tok}` } : {}),
  };

  try {
    return await runWithRetry(async () => {
      const { controller, clear } = makeTimeoutController(timeoutMs, signal);
      try {
        const res = await fetch(`${BASE}${path}`, {
          method,
          headers,
          signal: controller.signal,
          ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
        });
        if (res.status === 401) clearStaleAuth();
        if (RETRYABLE_STATUS.has(res.status)) {
          const err = new Error(`Request failed (${res.status})`);
          err.retryable = true;
          throw err;
        }
        const payload = await res.json().catch(() => ({}));
        if (!res.ok || payload.success === false) {
          const msg = payload.message || `Request failed (${res.status})`;
          recordError(path, res.status, msg);
          const err = new Error(msg);
          err.status = res.status;
          throw err;
        }
        return payload.data ?? payload;
      } catch (err) {
        if (err?.name === 'AbortError') {
          if (signal?.aborted) {
            const cancelled = new Error('Request cancelled');
            cancelled.name = 'AbortError';
            cancelled.callerAborted = true;
            throw cancelled;
          }
          const timeoutErr = new Error('Request timed out. Check your connection and retry.');
          timeoutErr.retryable = true;
          recordError(path, 'TIMEOUT', timeoutErr.message);
          throw timeoutErr;
        }
        throw err;
      } finally {
        clear();
      }
    }, signal);
  } catch (err) {
    if (err?.name !== 'AbortError' && !err?.status) {
      recordError(path, 'NET', err?.message || 'Network error');
    }
    throw err;
  }
}

export async function apiUpload(path, { file, token, signal, timeoutMs = 45000, fields } = {}) {
  const tok = token ?? getToken();
  const form = new FormData();
  const fileField = fields?.__fileField || 'image';
  form.append(fileField, file);
  if (fields && typeof fields === 'object') {
    for (const [key, value] of Object.entries(fields)) {
      if (key === '__fileField') continue;
      if (value !== undefined && value !== null) form.append(key, String(value));
    }
  }

  try {
    return await runWithRetry(async () => {
      const { controller, clear } = makeTimeoutController(timeoutMs, signal);
      try {
        const res = await fetch(`${BASE}${path}`, {
          method: 'POST',
          headers: tok ? { Authorization: `Bearer ${tok}` } : {},
          body: form,
          signal: controller.signal,
        });
        if (res.status === 401) clearStaleAuth();
        if (RETRYABLE_STATUS.has(res.status)) {
          const err = new Error(`Upload failed (${res.status})`);
          err.retryable = true;
          throw err;
        }
        const payload = await res.json().catch(() => ({}));
        if (!res.ok || payload.success === false) {
          const msg = payload.message || `Request failed (${res.status})`;
          recordError(path, res.status, msg);
          const err = new Error(msg);
          err.status = res.status;
          throw err;
        }
        return payload.data ?? payload;
      } catch (err) {
        if (err?.name === 'AbortError') {
          if (signal?.aborted) {
            const cancelled = new Error('Upload cancelled');
            cancelled.name = 'AbortError';
            cancelled.callerAborted = true;
            throw cancelled;
          }
          const timeoutErr = new Error('Upload timed out. Please retry.');
          timeoutErr.retryable = true;
          recordError(path, 'TIMEOUT', timeoutErr.message);
          throw timeoutErr;
        }
        throw err;
      } finally {
        clear();
      }
    }, signal);
  } catch (err) {
    if (err?.name !== 'AbortError' && !err?.status) {
      recordError(path, 'NET', err?.message || 'Upload failed');
    }
    throw err;
  }
}

let healthWarmAt = 0;

/** Silent backend warm-up so Railway cold starts finish before the user taps Save. */
export function warmUpBackend(force = false) {
  const now = Date.now();
  if (!force && now - healthWarmAt < 20000) return;
  healthWarmAt = now;
  try {
    const root = BASE.replace(/\/api\/?$/, '');
    const url = `${root}/actuator/health`;
    fetch(url, { method: 'GET', cache: 'no-store', keepalive: true }).catch(() => {});
  } catch { /* ignore */ }
}
