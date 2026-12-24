import { api } from '/js/api.js';
import { requireAuth } from '/js/auth.js';
import { renderAppShell } from '/js/layout.js';
import {
  applyApiError, clearFormErrors, el, renderEmpty, renderError, renderLoading, setLoading, toast
} from '/js/ui.js';
import { required, validateForm } from '/js/validators.js';

const user = await requireAuth();
renderAppShell(user, { active: 'categories', title: 'Categories' });

if (user.role !== 'COMPANY_ADMIN') {
  document.querySelector('.content').replaceChildren(
    el('div', { class: 'alert alert-error', text: 'Only company admins can manage categories.' }));
} else {
  await init();
}

async function init() {
  const body = document.getElementById('categories-body');
  const form = document.getElementById('category-form');
  const title = document.getElementById('cat-form-title');
  const submit = document.getElementById('cat-submit');
  const cancel = document.getElementById('cat-cancel');
  let editing = null; // the category being edited, or null when adding

  function resetForm() {
    editing = null;
    clearFormErrors(form);
    form.reset();
    title.textContent = 'Add a category';
    submit.textContent = 'Add category';
    cancel.classList.add('hidden');
  }

  function startEdit(category) {
    editing = category;
    clearFormErrors(form);
    form.elements.name.value = category.name;
    form.elements.description.value = category.description || '';
    title.textContent = `Edit "${category.name}"`;
    submit.textContent = 'Save changes';
    cancel.classList.remove('hidden');
    form.elements.name.focus();
    form.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  async function load() {
    renderLoading(body, 4);
    try {
      const { data } = await api.get('/api/categories?includeInactive=true');
      if (data.length === 0) {
        renderEmpty(body, 'No categories yet', 'Add a category so customers can create tickets.', 'tag');
        return;
      }
      const rows = data.map((c) => el('tr', {},
        el('td', {}, el('strong', { text: c.name })),
        el('td', { text: c.description || '-' }),
        el('td', {}, el('span', { class: `badge ${c.status === 'ACTIVE' ? 'badge-success' : 'badge-muted'}`,
          text: c.status === 'ACTIVE' ? 'Active' : 'Inactive' })),
        el('td', {}, el('div', { class: 'row-actions' },
          el('button', { class: 'btn btn-secondary btn-sm', type: 'button', text: 'Edit', onclick: () => startEdit(c) }),
          el('button', { class: 'btn btn-secondary btn-sm', type: 'button',
            text: c.status === 'ACTIVE' ? 'Deactivate' : 'Activate', onclick: () => toggle(c) })))));
      body.replaceChildren(el('div', { class: 'table-wrap' }, el('table', { class: 'table' },
        el('thead', {}, el('tr', {}, ...['Name', 'Description', 'Status', 'Actions']
          .map((h) => el('th', { scope: 'col', text: h })))),
        el('tbody', {}, ...rows))));
    } catch (error) {
      renderError(body, error.message, load);
    }
  }

  async function toggle(category) {
    const next = category.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    try {
      await api.put(`/api/categories/${category.id}`, {
        name: category.name, description: category.description, status: next });
      toast(`"${category.name}" was ${next === 'ACTIVE' ? 'activated' : 'deactivated'}`, 'success');
      await load();
    } catch (error) {
      toast(error.message, 'error');
    }
  }

  cancel.addEventListener('click', resetForm);

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    if (!validateForm(form, { name: required('Category name') })) return;
    setLoading(submit, true, 'Saving...');
    const payload = {
      name: form.elements.name.value.trim(),
      description: form.elements.description.value.trim() || null
    };
    try {
      if (editing) {
        await api.put(`/api/categories/${editing.id}`, { ...payload, status: editing.status });
        toast('Category updated', 'success');
      } else {
        await api.post('/api/categories', payload);
        toast('Category added', 'success');
      }
      setLoading(submit, false); // restore the button first, then reset the form labels
      resetForm();
      await load();
    } catch (error) {
      setLoading(submit, false);
      clearFormErrors(form);
      applyApiError(form, error);
    }
  });

  await load();
}
