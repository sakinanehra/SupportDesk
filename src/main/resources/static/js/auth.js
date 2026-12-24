import { api, ApiError } from './api.js';

const NEVER = () => new Promise(() => {}); // used after a redirect so no further page code runs

/** Returns the signed-in user, or null when nobody is signed in. */
export async function fetchCurrentUser() {
  try {
    const response = await api.get('/api/auth/me', { skipAuthRedirect: true });
    return response.data;
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) return null;
    throw error;
  }
}

/** Guard for protected pages. Sends visitors to the right place if they should not be here. */
export async function requireAuth({ allowPasswordChange = false } = {}) {
  const user = await fetchCurrentUser();
  if (!user) {
    window.location.replace('/login.html');
    return NEVER();
  }
  if (user.mustChangePassword && !allowPasswordChange) {
    window.location.replace('/change-password.html');
    return NEVER();
  }
  return user;
}

/** For login/register pages: signed-in users are sent on to the app. */
export async function redirectIfSignedIn() {
  let user = null;
  try {
    user = await fetchCurrentUser();
  } catch {
    return; // server unreachable: let the visitor see the form and fail on submit
  }
  if (user) {
    window.location.replace(user.mustChangePassword ? '/change-password.html' : '/app/dashboard.html');
    await NEVER();
  }
}

export function homeFor(user) {
  return user.mustChangePassword ? '/change-password.html' : '/app/dashboard.html';
}

export async function signOut() {
  try {
    await api.post('/api/auth/logout', undefined, { skipAuthRedirect: true });
  } catch {
    // even if the call fails, leave the app
  }
  window.location.replace('/login.html');
}

export const ROLE_LABELS = {
  COMPANY_ADMIN: 'Company Admin',
  SUPPORT_AGENT: 'Support Agent',
  CUSTOMER: 'Customer'
};
