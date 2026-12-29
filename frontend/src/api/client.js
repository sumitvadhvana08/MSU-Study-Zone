/**
 * MSUStudyZone API HTTP Client
 * Wraps fetch with credentials, CSRF token propagation, and standard JSON handling.
 */

// Helper to extract CSRF token from cookie
function getCookie(name) {
  const value = `; ${document.cookie}`;
  const parts = value.split(`; ${name}=`);
  if (parts.length === 2) return parts.pop().split(';').shift();
  return null;
}

export async function request(url, options = {}) {
  const defaultHeaders = {};

  // For non-GET requests and non-FormData, set JSON Content-Type
  const isFormData = options.body instanceof FormData;
  if (!isFormData && options.method && options.method.toUpperCase() !== 'GET') {
    defaultHeaders['Content-Type'] = 'application/json';
  }

  // Set CSRF token header if present in cookies
  const csrfToken = getCookie('XSRF-TOKEN');
  if (csrfToken && options.method && !['GET', 'HEAD', 'OPTIONS'].includes(options.method.toUpperCase())) {
    defaultHeaders['X-XSRF-TOKEN'] = decodeURIComponent(csrfToken);
  }

  let response;
  try {
    response = await fetch(url, {
      credentials: 'include', // Ensures JSESSIONID cookie is exchanged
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
