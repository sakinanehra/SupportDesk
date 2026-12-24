import { api, ApiError } from '/js/api.js';
import { homeFor, redirectIfSignedIn } from '/js/auth.js';
import { applyApiError, clearFormErrors, setLoading, showFormError } from '/js/ui.js';
import { emailRule, required, validateForm } from '/js/validators.js';

await redirectIfSignedIn();

const form = document.getElementById('login-form');
const notice = document.getElementById('notice');
const params = new URLSearchParams(window.location.search);

if (params.has('registered')) {
  notice.textContent = 'Your account is ready. Please sign in.';
  notice.className = 'alert alert-success';
} else if (params.get('reason') === 'expired') {
  notice.textContent = 'Your session has expired. Please sign in again.';
  notice.className = 'alert alert-info';
} else if (params.has('company')) {
  notice.textContent = 'Workspace created. Sign in with the admin account you just made.';
  notice.className = 'alert alert-success';
}

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  const ok = validateForm(form, {
    email: emailRule(),
    password: required('Password')
  });
  if (!ok) return;

  const button = document.getElementById('submit-btn');
  setLoading(button, true, 'Signing in...');
  try {
    const response = await api.post(
      '/api/auth/login',
      { email: form.elements.email.value.trim(), password: form.elements.password.value },
      { skipAuthRedirect: true }
    );
    window.location.replace(homeFor(response.data));
  } catch (error) {
    clearFormErrors(form);
    if (error instanceof ApiError && error.errors.length) applyApiError(form, error);
    else showFormError(form, error.message);
    form.elements.password.value = '';
    setLoading(button, false);
  }
});
