import { api } from '/js/api.js';
import { requireAuth } from '/js/auth.js';
import { renderAppShell } from '/js/layout.js';
import { applyApiError, clearFormErrors, el, renderError, setLoading } from '/js/ui.js';
import { required, validateForm } from '/js/validators.js';

const user = await requireAuth();
renderAppShell(user, { active: 'new-ticket', title: 'New ticket' });

const card = document.getElementById('new-ticket-body');

if (user.role !== 'CUSTOMER') {
  card.replaceChildren(el('div', { class: 'alert alert-info', text: 'Only customers can create tickets.' }));
} else {
  const form = document.getElementById('ticket-form');
  const select = form.elements.categoryId;

  try {
    const { data: categories } = await api.get('/api/categories');
    if (categories.length === 0) {
      card.replaceChildren(el('div', { class: 'alert alert-warning',
        text: 'No categories are available yet. Please contact the company.' }));
    }
    categories.forEach((c) => select.append(el('option', { value: String(c.id), text: c.name })));
  } catch (error) {
    renderError(card, error.message, () => window.location.reload());
  }

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const ok = validateForm(form, {
      subject: required('Subject'),
      categoryId: (value) => (value ? null : 'Please choose a category'),
      description: required('Description')
    });
    if (!ok) return;

    const button = document.getElementById('submit-btn');
    setLoading(button, true, 'Submitting...');
    try {
      const { data } = await api.post('/api/tickets', {
        subject: form.elements.subject.value.trim(),
        description: form.elements.description.value.trim(),
        categoryId: Number(form.elements.categoryId.value),
        priority: form.elements.priority.value
      });
      window.location.replace(`/app/ticket-detail.html?id=${data.id}`);
    } catch (error) {
      clearFormErrors(form);
      applyApiError(form, error);
      setLoading(button, false);
    }
  });
}
