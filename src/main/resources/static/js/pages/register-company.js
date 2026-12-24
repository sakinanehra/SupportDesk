import { api } from '/js/api.js';
import { redirectIfSignedIn } from '/js/auth.js';
import { applyApiError, clearFormErrors, setLoading } from '/js/ui.js';
import {
  confirmRule, emailRule, isSlug, passwordRule, required, slugify, validateForm
} from '/js/validators.js';

await redirectIfSignedIn();

const form = document.getElementById('company-form');
const slugInput = form.elements.slug;
const preview = document.getElementById('slug-preview');
let slugEditedByHand = false;

const updatePreview = () => {
  preview.textContent = `${window.location.origin}/register.html?company=${slugInput.value || 'your-workspace'}`;
};

// Suggest a workspace URL name from the company name until the user types their own.
form.elements.companyName.addEventListener('input', () => {
  if (!slugEditedByHand) {
    slugInput.value = slugify(form.elements.companyName.value);
    updatePreview();
  }
});
slugInput.addEventListener('input', () => {
  slugEditedByHand = true;
  updatePreview();
});
updatePreview();

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  const ok = validateForm(form, {
    companyName: required('Company name'),
    slug: (value) => (!value.trim() ? 'Workspace URL name is required'
      : isSlug(value.trim()) ? null : 'Use 3-60 lowercase letters, numbers and single hyphens (e.g. acme-support)'),
    companyEmail: emailRule('Company email'),
    adminName: required('Your name'),
    adminEmail: emailRule('Your email'),
    adminPassword: passwordRule(),
    confirmPassword: confirmRule('adminPassword')
  });
  if (!ok) return;

  const button = document.getElementById('submit-btn');
  setLoading(button, true, 'Creating workspace...');
  try {
    // confirmPassword is intentionally NOT sent: it is a client-side check only.
    await api.post('/api/companies', {
      companyName: form.elements.companyName.value.trim(),
      slug: slugInput.value.trim(),
      companyEmail: form.elements.companyEmail.value.trim(),
      adminName: form.elements.adminName.value.trim(),
      adminEmail: form.elements.adminEmail.value.trim(),
      adminPassword: form.elements.adminPassword.value
    });
    window.location.replace('/login.html?company=created');
  } catch (error) {
    clearFormErrors(form);
    applyApiError(form, error);
    setLoading(button, false);
  }
});
