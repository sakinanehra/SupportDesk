import { api, ApiError } from '/js/api.js';
import { redirectIfSignedIn } from '/js/auth.js';
import { applyApiError, clearFormErrors, renderError, renderLoading, setLoading } from '/js/ui.js';
import { confirmRule, emailRule, passwordRule, required, validateForm } from '/js/validators.js';

await redirectIfSignedIn();

const slug = new URLSearchParams(window.location.search).get('company');
const status = document.getElementById('company-status');
const form = document.getElementById('register-form');
const heading = document.getElementById('company-heading');

async function loadCompany() {
  if (!slug) {
    renderError(status, 'This registration link is incomplete. Please ask your support provider for the correct link.');
    return;
  }
  renderLoading(status);
  try {
    const response = await api.get(`/api/companies/public/${encodeURIComponent(slug)}`, { skipAuthRedirect: true });
    status.classList.add('hidden');
    heading.textContent = `Create your account with ${response.data.name}`;
    heading.classList.remove('hidden');
    form.classList.remove('hidden');
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      renderError(status, 'We could not find this support portal. Please check the link you were given.');
    } else {
      renderError(status, error.message, loadCompany);
    }
  }
}

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  const ok = validateForm(form, {
    name: required('Name'),
    email: emailRule(),
    password: passwordRule(),
    confirmPassword: confirmRule('password')
  });
  if (!ok) return;

  const button = document.getElementById('submit-btn');
  setLoading(button, true, 'Creating account...');
  try {
    await api.post('/api/auth/register', {
      companySlug: slug,
      name: form.elements.name.value.trim(),
      email: form.elements.email.value.trim(),
      password: form.elements.password.value
    }, { skipAuthRedirect: true });
    window.location.replace('/login.html?registered=1');
  } catch (error) {
    clearFormErrors(form);
    applyApiError(form, error);
    setLoading(button, false);
  }
});

await loadCompany();
