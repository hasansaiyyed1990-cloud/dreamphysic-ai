// Single source of truth for the backend base URL at build time.
//
// A native (Capacitor) build has no dev-server proxy, so a relative "/api" would
// resolve to https://localhost/api inside the WebView. Production builds therefore
// fall back to the hosted backend when VITE_API_BASE_URL is not provided, which
// makes `npm run build && npx cap sync android` reproducible from a fresh clone
// without any gitignored .env file.
export const PRODUCTION_API_BASE_URL = 'https://dreamphysic-ai-production.up.railway.app/api';

const configured = (import.meta.env.VITE_API_BASE_URL || '').trim();

export const API_BASE_URL = (
  configured || (import.meta.env.PROD ? PRODUCTION_API_BASE_URL : '/api')
).replace(/\/$/, '');
