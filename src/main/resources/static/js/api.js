// The only place that talks to the backend. Handles JSON, the CSRF header and error normalisation.

const CSRF_COOKIE = 'XSRF-TOKEN';
const CSRF_HEADER = 'X-XSRF-TOKEN';

export class ApiError extends Error {
  constructor(status, message, errors = []) {
    super(message);
    this.status = status;
    this.errors = errors;
  }
}

function readCookie(name) {
  const match = document.cookie.split('; ').find((row) => row.startsWith(`${name}=`));
  return match ? decodeURIComponent(match.split('=')[1]) : null;
}

async function ensureCsrfToken() {
  if (!readCookie(CSRF_COOKIE)) {
    await fetch('/api/auth/csrf', { credentials: 'same-origin' });
  }
  return readCookie(CSRF_COOKIE);
}

/**
 * options.skipAuthRedirect: do not bounce to the login page on 401 (used by login and "who am I" checks).
 */
async function request(method, url, body, options = {}) {
  const headers = { Accept: 'application/json' };
  const init = { method, headers, credentials: 'same-origin' };

  if (method !== 'GET') {
    const token = await ensureCsrfToken();
    if (token) headers[CSRF_HEADER] = token;
  }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
    init.body = JSON.stringify(body);
  }

  let response;
  try {
    response = await fetch(url, init);
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Check your connection and try again.');
  }

  let payload = null;
  try {
    payload = await response.json();
  } catch {
    // non-JSON response; handled below
  }

  if (!response.ok) {
    if (response.status === 401 && !options.skipAuthRedirect) {
      window.location.replace('/login.html?reason=expired');
      return new Promise(() => {}); // never resolves: the page is navigating away
    }
    throw new ApiError(
      response.status,
      payload?.message || 'The request could not be completed. Please try again.',
      payload?.errors || []
    );
  }
  return payload;
}

export const api = {
  get: (url, options) => request('GET', url, undefined, options),
  post: (url, body, options) => request('POST', url, body, options),
  put: (url, body, options) => request('PUT', url, body, options),
  patch: (url, body, options) => request('PATCH', url, body, options),
  delete: (url, options) => request('DELETE', url, undefined, options)
};
