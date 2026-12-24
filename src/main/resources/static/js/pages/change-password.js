import { api } from '/js/api.js';
import { requireAuth, signOut } from '/js/auth.js';
import { applyApiError, clearFormErrors, setLoading, toast } from '/js/ui.js';
import { confirmRule, passwordRule, required, validateForm } from '/js/validators.js';

const user = await requireAuth({ allowPasswordChange: true });
const form = document.getElementById('password-form');

if (user.mustChangePassword) {
  document.getElementById('forced-notice').classList.remove('hidden');
  document.getElementById('cancel-link').classList.add('hidden');
}
document.getElementById('sign-out-btn').addEventListener('click', signOut);

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  const ok = validateForm(form, {
    currentPassword: required('Current password'),
    newPassword: passwordRule(),
    confirmPassword: confirmRule('newPassword')
  });
  if (!ok) return;

  const button = document.getElementById('submit-btn');
  setLoading(button, true, 'Saving...');
  try {
    await api.post('/api/auth/change-password', {
      currentPassword: form.elements.currentPassword.value,
      newPassword: form.elements.newPassword.value
    });
    toast('Password changed. Redirecting...', 'success');
    setTimeout(() => window.location.replace('/app/dashboard.html'), 700);
  } catch (error) {
    clearFormErrors(form);
    applyApiError(form, error);
    setLoading(button, false);
  }
});
