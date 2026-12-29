/**
 * MSUStudyZone API HTTP Client
 * Wraps fetch with credentials, CSRF token propagation, standard JSON handling,
 * in-flight GET deduplication, and a short-TTL cache for structural catalog endpoints only.
 * NEVER caches private user data.
 */

// Base URL comes from VITE_API_BASE_URL (empty string uses same-origin /api proxy or bundled backend).
const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '').trim().replace(/\/+$/, '');

function resolveUrl(url) {
  if (!url || /^https?:\/\//i.test(url)) {
    return url;
  }
  return `${API_BASE_URL}${url.startsWith('/') ? url : `/${url}`}`;
}

const CATALOG_CACHE_TTL_MS = 2 * 60 * 1000; // 2 minutes
const catalogCache = new Map(); // url -> { data, expiresAt }
const inFlightGets = new Map(); // url -> Promise

function isCatalogGet(url) {
  return (
    url.startsWith('/api/public/branches') ||
    url.startsWith('/api/public/subjects') ||
    url.startsWith('/api/admin/branches') ||
    url.startsWith('/api/admin/semesters') ||
    url.startsWith('/api/admin/subjects')
  );
}

function isCatalogMutation(url, method) {
  if (!method || method === 'GET' || method === 'HEAD' || method === 'OPTIONS') {
    return false;
  }
  return (
    url.startsWith('/api/admin/branches') ||
    url.startsWith('/api/admin/semesters') ||
    url.startsWith('/api/admin/subjects')
  );
}

export function clearCatalogCache() {
  catalogCache.clear();
  inFlightGets.clear();
}

// Helper to extract CSRF token from cookie
function getCookie(name) {
  const value = `; ${document.cookie}`;
  const parts = value.split(`; ${name}=`);
  if (parts.length === 2) return parts.pop().split(';').shift();
  return null;
}

async function performFetch(url, options) {
  const defaultHeaders = {};
  const method = (options.method || 'GET').toUpperCase();

  // For non-GET requests and non-FormData, set JSON Content-Type
  const isFormData = options.body instanceof FormData;
  if (!isFormData && method !== 'GET') {
    defaultHeaders['Content-Type'] = 'application/json';
  }

  // Set CSRF token header if present in cookies
  const csrfToken = getCookie('XSRF-TOKEN');
  if (csrfToken && !['GET', 'HEAD', 'OPTIONS'].includes(method)) {
    defaultHeaders['X-XSRF-TOKEN'] = decodeURIComponent(csrfToken);
  }

  let response;
  try {
    response = await fetch(resolveUrl(url), {
      credentials: 'include', // Ensures JSESSIONID & XSRF-TOKEN cookies are exchanged
      ...options,
      headers: {
        ...defaultHeaders,
        ...options.headers,
      },
    });
  } catch (networkErr) {
    const err = new Error('Cannot reach the server. Please make sure the backend is running and try again.');
    err.status = 0;
    throw err;
  }

  // Handle file blob stream
  if (options.responseType === 'blob') {
    if (!response.ok) {
      const errorJson = await response.json().catch(() => ({}));
      throw new Error(errorJson.message || `Download failed with status ${response.status}`);
    }
    return response.blob();
  }

  // Handle standard JSON response
  let data;
  const contentType = response.headers.get('content-type') || '';
  if (contentType.includes('application/json')) {
    data = await response.json();
  } else {
    data = { message: await response.text() };
  }

  if (!response.ok) {
    const errorMsg = data.message || data.error || `HTTP error ${response.status}`;
    const error = new Error(errorMsg);
    error.status = response.status;
    error.details = data.details || [];
    throw error;
  }

  return data;
}

export async function request(url, options = {}) {
  const method = (options.method || 'GET').toUpperCase();
  const isGet = method === 'GET' && options.responseType !== 'blob';

  if (isGet) {
    const canCache = isCatalogGet(url) && !options.skipCache;
    if (canCache) {
      const cached = catalogCache.get(url);
      if (cached && cached.expiresAt > Date.now()) {
        return cached.data;
      }
    }

    const existingPromise = inFlightGets.get(url);
    if (existingPromise) {
      return existingPromise;
    }

    const promise = performFetch(url, options)
      .then((data) => {
        if (canCache) {
          catalogCache.set(url, { data, expiresAt: Date.now() + CATALOG_CACHE_TTL_MS });
        }
        return data;
      })
      .finally(() => {
        inFlightGets.delete(url);
      });

    inFlightGets.set(url, promise);
    return promise;
  }

  const data = await performFetch(url, options);
  if (isCatalogMutation(url, method)) {
    clearCatalogCache();
  }
  return data;
}

export async function downloadFile(url, fallbackName = 'download.pdf') {
  const blob = await request(url, { method: 'GET', responseType: 'blob' });
  const objectUrl = window.URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = objectUrl;
  a.download = fallbackName;
  document.body.appendChild(a);
  a.click();
  a.remove();
  window.URL.revokeObjectURL(objectUrl);
}

export async function viewFile(url) {
  const blob = await request(url, { method: 'GET', responseType: 'blob' });
  const objectUrl = window.URL.createObjectURL(blob);
  const win = window.open(objectUrl, '_blank');
  if (!win) {
    window.location.href = objectUrl;
  }
  // Release the blob URL after the browser tab has time to load it
  setTimeout(() => window.URL.revokeObjectURL(objectUrl), 60000);
}
