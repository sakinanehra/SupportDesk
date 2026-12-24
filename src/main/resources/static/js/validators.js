import { clearFormErrors, setFieldError } from './ui.js';

// These rules mirror the server (PasswordRules.java and the DTO annotations).
// The server ALWAYS validates again; this only gives instant feedback.
export const PASSWORD_MESSAGE = 'Password must be 8-72 characters and contain at least one letter and one number.';

export const isEmail = (value) => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value);
export const isStrongPassword = (value) => /^(?=.*[A-Za-z])(?=.*\d).{8,72}$/.test(value);
export const isSlug = (value) => value.length >= 3 && value.length <= 60 && /^[a-z0-9]+(-[a-z0-9]+)*$/.test(value);

export function slugify(text) {
  return text
    .toLowerCase()
    .normalize('NFKD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 60)
    .replace(/-+$/g, '');
}

/**
 * rules: { fieldName: (value, form) => 'error message' | null }
 * Shows errors, focuses the first invalid field and returns true when everything is valid.
 */
export function validateForm(form, rules) {
  clearFormErrors(form);
  let firstInvalid = null;
  for (const [name, rule] of Object.entries(rules)) {
    const input = form.elements[name];
    const message = rule(input.value.trim ? input.value : '', form);
    if (message) {
      setFieldError(form, name, message);
      firstInvalid = firstInvalid || input;
    }
  }
  if (firstInvalid) firstInvalid.focus();
  return !firstInvalid;
}

export const required = (label) => (value) => (value.trim() ? null : `${label} is required`);
export const emailRule = (label = 'Email') => (value) =>
  !value.trim() ? `${label} is required` : isEmail(value.trim()) ? null : `${label} must be a valid email address`;
export const passwordRule = () => (value) =>
  !value ? 'Password is required' : isStrongPassword(value) ? null : PASSWORD_MESSAGE;
export const confirmRule = (otherField) => (value, form) =>
  value === form.elements[otherField].value ? null : 'Passwords do not match';
