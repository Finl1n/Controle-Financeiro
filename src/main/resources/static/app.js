const TOKEN_KEY = 'financas_token';

const state = {
  month: new Date().toISOString().slice(0, 7),
  filters: {
    categoryId: '',
    search: '',
    startDate: '',
    endDate: '',
    recurring: ''
  },
  categories: [],
  dashboard: null,
  report: null,
  incomes: [],
  expenses: [],
  goals: [],
  auth: {
    token: localStorage.getItem(TOKEN_KEY) || '',
    username: localStorage.getItem('financas_username') || '',
    role: localStorage.getItem('financas_role') || ''
  }
};

const money = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const dateFmt = new Intl.DateTimeFormat('pt-BR');

const els = {
  authState: document.getElementById('authState'),
  loginForm: document.getElementById('loginForm'),
  logoutBtn: document.getElementById('logoutBtn'),
  monthPicker: document.getElementById('monthPicker'),
  filterCategory: document.getElementById('filterCategory'),
  searchFilter: document.getElementById('searchFilter'),
  startDateFilter: document.getElementById('startDateFilter'),
  endDateFilter: document.getElementById('endDateFilter'),
  recurringFilter: document.getElementById('recurringFilter'),
  refreshBtn: document.getElementById('refreshBtn'),
  exportPdfBtn: document.getElementById('exportPdfBtn'),
  exportExcelBtn: document.getElementById('exportExcelBtn'),
  summaryCards: document.getElementById('summaryCards'),
  historyChart: document.getElementById('historyChart'),
  reportMonthLabel: document.getElementById('reportMonthLabel'),
  incomeCategories: document.getElementById('incomeCategories'),
  expenseCategories: document.getElementById('expenseCategories'),
  incomeCategorySelect: document.getElementById('incomeCategorySelect'),
  expenseCategorySelect: document.getElementById('expenseCategorySelect'),
  incomesTable: document.getElementById('incomesTable'),
  expensesTable: document.getElementById('expensesTable'),
  goalsTable: document.getElementById('goalsTable'),
  categoriesTable: document.getElementById('categoriesTable'),
  categoryForm: document.getElementById('categoryForm'),
  incomeForm: document.getElementById('incomeForm'),
  expenseForm: document.getElementById('expenseForm'),
  goalForm: document.getElementById('goalForm'),
  toast: document.getElementById('toast'),
  formsSection: document.getElementById('formsSection')
};

function showToast(message) {
  els.toast.textContent = message;
  els.toast.classList.remove('hidden');
  clearTimeout(showToast.timer);
  showToast.timer = setTimeout(() => els.toast.classList.add('hidden'), 2600);
}

async function request(path, options = {}) {
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  if (state.auth.token) {
    headers.Authorization = `Bearer ${state.auth.token}`;
  }

  const response = await fetch(path, { ...options, headers });

  if (response.status === 401) {
    logout(true);
    throw new Error('Sua sessão expirou. Entre novamente.');
  }

  if (!response.ok) {
    let payload;
    try {
      payload = await response.json();
    } catch {
      payload = { message: 'Erro inesperado' };
    }
    throw new Error(payload.message || 'Erro inesperado');
  }

  if (response.status === 204) {
    return null;
  }

  return response.json();
}

function formatMoney(value) {
  return money.format(Number(value || 0));
}

function formatDate(value) {
  return value ? dateFmt.format(new Date(`${value}T00:00:00`)) : '-';
}

function safePercent(numerator, denominator) {
  if (!denominator) return 0;
  return Math.min(100, Math.max(0, (numerator / denominator) * 100));
}

function getCategoryName(id) {
  const category = state.categories.find(item => String(item.id) === String(id));
  return category ? category.name : `#${id}`;
}

function currentFilterParams() {
  const params = new URLSearchParams();
  params.set('month', state.month);
  if (state.filters.categoryId) params.set('categoryId', state.filters.categoryId);
  if (state.filters.search) params.set('search', state.filters.search);
  if (state.filters.startDate) params.set('startDate', state.filters.startDate);
  if (state.filters.endDate) params.set('endDate', state.filters.endDate);
  if (state.filters.recurring) params.set('recurring', state.filters.recurring);
  return params;
}

function reportParams() {
  const params = new URLSearchParams();
  params.set('month', state.month);
  if (state.filters.categoryId) params.set('categoryId', state.filters.categoryId);
  return params;
}

function renderAuth() {
  if (state.auth.token) {
    els.authState.innerHTML = `<strong>${state.auth.username}</strong><br><span class="muted">${state.auth.role || 'USER'}</span>`;
    els.loginForm.classList.add('hidden');
    els.logoutBtn.classList.remove('hidden');
    els.formsSection.classList.remove('hidden');
  } else {
    els.authState.textContent = 'Acesse com o usuário admin inicial.';
    els.loginForm.classList.remove('hidden');
    els.logoutBtn.classList.add('hidden');
    els.formsSection.classList.add('hidden');
  }
}

function renderSummaryCards() {
  const cards = [
    { label: 'Receitas', value: formatMoney(state.dashboard.totalRevenue), hint: `Mês ${state.dashboard.month}`, tone: 'success' },
    { label: 'Despesas', value: formatMoney(state.dashboard.totalExpense), hint: 'Total gasto no período', tone: 'danger' },
    { label: 'Saldo', value: formatMoney(state.dashboard.balance), hint: `${state.dashboard.savingsRate.toFixed(2)}% de taxa de poupança`, tone: 'info' },
    { label: 'Categorias', value: state.categories.length, hint: 'Receitas e despesas cadastradas', tone: 'info' },
    { label: 'Metas ativas', value: state.goals.filter(goal => goal.status === 'ATIVA').length, hint: 'Acompanhamento em andamento', tone: 'success' }
  ];

  els.summaryCards.innerHTML = cards.map(card => `
    <article class="stat">
      <div class="label">${card.label}</div>
      <div class="value">${card.value}</div>
      <div class="hint">${card.hint}</div>
    </article>
  `).join('');
}

function renderHistory() {
  const values = state.dashboard.monthlyHistory;
  const maxValue = Math.max(...values.flatMap(item => [Number(item.revenue), Number(item.expense), Math.abs(Number(item.balance))]), 1);

  els.historyChart.innerHTML = values.map(item => `
    <div class="month-bar">
      <strong>${item.month}</strong>
      <div>
        <div class="muted">Receita</div>
        <div class="bar-track"><div class="bar-fill revenue" style="width:${safePercent(Number(item.revenue), maxValue)}%"></div></div>
      </div>
      <div>
        <div class="muted">Despesa</div>
        <div class="bar-track"><div class="bar-fill expense" style="width:${safePercent(Number(item.expense), maxValue)}%"></div></div>
      </div>
      <div>
        <div class="muted">Saldo</div>
        <div class="bar-track"><div class="bar-fill balance" style="width:${safePercent(Math.abs(Number(item.balance)), maxValue)}%"></div></div>
      </div>
    </div>
  `).join('');
}

function renderCategoryBars(target, items) {
  const total = items.reduce((sum, item) => sum + Number(item.amount || 0), 0) || 1;
  target.innerHTML = items.length ? items.map(item => `
    <div class="category-item">
      <div class="category-row">
        <span>${item.categoryName}</span>
        <span>${formatMoney(item.amount)}</span>
      </div>
      <div class="category-track">
        <div class="category-fill" style="width:${safePercent(Number(item.amount), total)}%;background:${item.color || '#60a5fa'}"></div>
      </div>
    </div>
  `).join('') : '<p class="muted">Sem dados para este mês.</p>';
}

function renderSelects() {
  const allOptions = ['<option value="">Todas</option>'];
  const categoryOptions = state.categories.map(category => `<option value="${category.id}">${category.name} (${category.nature})</option>`);
  const incomeOptions = state.categories.filter(category => category.nature === 'RECEITA')
    .map(category => `<option value="${category.id}">${category.name}</option>`)
    .join('');
  const expenseOptions = state.categories.filter(category => category.nature === 'DESPESA')
    .map(category => `<option value="${category.id}">${category.name}</option>`)
    .join('');

  els.filterCategory.innerHTML = allOptions.join('') + categoryOptions.join('');
  els.incomeCategorySelect.innerHTML = incomeOptions || '<option value="">Cadastre uma categoria de receita</option>';
  els.expenseCategorySelect.innerHTML = expenseOptions || '<option value="">Cadastre uma categoria de despesa</option>';
  els.filterCategory.value = state.filters.categoryId || '';
}

function renderTable(container, columns, rows) {
  if (!rows.length) {
    container.innerHTML = '<p class="muted">Nenhum registro encontrado.</p>';
    return;
  }

  container.innerHTML = `
    <table>
      <thead><tr>${columns.map(column => `<th>${column}</th>`).join('')}</tr></thead>
      <tbody>
        ${rows.map(row => `<tr>${row.map(cell => `<td>${cell}</td>`).join('')}</tr>`).join('')}
      </tbody>
    </table>
  `;
}

function renderTables() {
  renderTable(
    els.incomesTable,
    ['Descrição', 'Valor', 'Data', 'Categoria', 'Origem'],
    state.incomes.map(item => [
      item.description,
      formatMoney(item.amount),
      formatDate(item.date),
      item.categoryName || getCategoryName(item.categoryId),
      item.source || '-'
    ])
  );

  renderTable(
    els.expensesTable,
    ['Descrição', 'Valor', 'Data', 'Categoria', 'Pagamento'],
    state.expenses.map(item => [
      item.description,
      formatMoney(item.amount),
      formatDate(item.date),
      item.categoryName || getCategoryName(item.categoryId),
      `${item.paymentMethod || '-'}${item.recurring ? ' • recorrente' : ''}`
    ])
  );

  renderTable(
    els.goalsTable,
    ['Meta', 'Progresso', 'Prazo', 'Status'],
    state.goals.map(item => [
      item.name,
      `
        <div class="muted">${formatMoney(item.currentAmount)} / ${formatMoney(item.targetAmount)}</div>
        <div class="bar-track" style="margin-top:8px"><div class="bar-fill info" style="width:${Math.min(100, Number(item.progressPercent || 0))}%;background:linear-gradient(90deg,#60a5fa,#a78bfa)"></div></div>
        <div class="muted">${Number(item.progressPercent || 0).toFixed(1)}%</div>
      `,
      formatDate(item.deadline),
      `<span class="pill ${item.status === 'ATIVA' ? 'success' : item.status === 'CONCLUIDA' ? 'info' : 'danger'}">${item.status}</span>`
    ])
  );

  renderTable(
    els.categoriesTable,
    ['Nome', 'Tipo', 'Cor'],
    state.categories.map(item => [
      item.name,
      `<span class="pill ${item.nature === 'RECEITA' ? 'success' : 'danger'}">${item.nature}</span>`,
      `<span style="display:inline-flex;align-items:center;gap:8px"><span style="width:12px;height:12px;border-radius:999px;background:${item.color}"></span>${item.color}</span>`
    ])
  );
}

function setMonthLabel(value) {
  const [year, month] = value.split('-').map(Number);
  const label = new Date(year, month - 1, 1).toLocaleDateString('pt-BR', { month: 'long', year: 'numeric' });
  els.reportMonthLabel.textContent = label.charAt(0).toUpperCase() + label.slice(1);
}

async function loadDashboard() {
  const query = currentFilterParams();
  const [dashboard, report, categories, incomes, expenses, goals] = await Promise.all([
    request(`/api/dashboard/summary?${reportParams().toString()}`),
    request(`/api/reports/monthly?${reportParams().toString()}`),
    request('/api/categories'),
    request(`/api/incomes?${query.toString()}`),
    request(`/api/expenses?${query.toString()}`),
    request('/api/goals')
  ]);

  state.dashboard = dashboard;
  state.report = report;
  state.categories = categories;
  state.incomes = incomes;
  state.expenses = expenses;
  state.goals = goals;

  renderSelects();
  renderSummaryCards();
  renderHistory();
  renderCategoryBars(els.incomeCategories, report.revenueByCategory);
  renderCategoryBars(els.expenseCategories, report.expenseByCategory);
  renderTables();
  setMonthLabel(state.month);
}

async function submitJson(path, payload) {
  await request(path, {
    method: 'POST',
    body: JSON.stringify(payload)
  });
  showToast('Registro salvo com sucesso.');
  await loadDashboard();
}

function logout(silent = false) {
  state.auth = { token: '', username: '', role: '' };
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem('financas_username');
  localStorage.removeItem('financas_role');
  renderAuth();
  if (!silent) {
    showToast('Sessão encerrada.');
  }
}

async function login(username, password) {
  const result = await request('/api/auth/login', {
    method: 'POST',
    body: JSON.stringify({ username, password })
  });
  state.auth = result;
  localStorage.setItem(TOKEN_KEY, result.token);
  localStorage.setItem('financas_username', result.username);
  localStorage.setItem('financas_role', result.role);
  renderAuth();
  showToast(`Bem-vindo, ${result.username}.`);
  await loadDashboard();
}

function downloadBlob(blob, fileName) {
  const url = window.URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = fileName;
  anchor.click();
  window.URL.revokeObjectURL(url);
}

async function exportFile(kind) {
  const endpoint = kind === 'pdf' ? '/api/reports/export/monthly.pdf' : '/api/reports/export/monthly.xlsx';
  const response = await fetch(`${endpoint}?${reportParams().toString()}`, {
    headers: state.auth.token ? { Authorization: `Bearer ${state.auth.token}` } : {}
  });

  if (response.status === 401) {
    logout(true);
    showToast('Sua sessão expirou. Entre novamente.');
    return;
  }

  if (!response.ok) {
    throw new Error('Falha ao exportar relatório.');
  }

  const blob = await response.blob();
  downloadBlob(blob, `relatorio-${state.month}.${kind === 'pdf' ? 'pdf' : 'xlsx'}`);
}

els.monthPicker.value = state.month;
els.searchFilter.value = state.filters.search;
els.startDateFilter.value = state.filters.startDate;
els.endDateFilter.value = state.filters.endDate;
els.recurringFilter.value = state.filters.recurring;

els.monthPicker.addEventListener('change', async () => {
  state.month = els.monthPicker.value || state.month;
  await loadDashboard();
});

els.filterCategory.addEventListener('change', async () => {
  state.filters.categoryId = els.filterCategory.value;
  await loadDashboard();
});

els.searchFilter.addEventListener('input', async event => {
  state.filters.search = event.target.value;
});

els.startDateFilter.addEventListener('change', async event => {
  state.filters.startDate = event.target.value;
});

els.endDateFilter.addEventListener('change', async event => {
  state.filters.endDate = event.target.value;
});

els.recurringFilter.addEventListener('change', async event => {
  state.filters.recurring = event.target.value;
});

els.refreshBtn.addEventListener('click', async () => {
  await loadDashboard();
});

els.exportPdfBtn.addEventListener('click', async () => {
  try {
    await exportFile('pdf');
  } catch (error) {
    showToast(error.message);
  }
});

els.exportExcelBtn.addEventListener('click', async () => {
  try {
    await exportFile('xlsx');
  } catch (error) {
    showToast(error.message);
  }
});

els.logoutBtn.addEventListener('click', () => logout());

els.loginForm.addEventListener('submit', async event => {
  event.preventDefault();
  const form = new FormData(event.currentTarget);
  try {
    await login(String(form.get('username')), String(form.get('password')));
  } catch (error) {
    showToast(error.message);
  }
});

els.categoryForm.addEventListener('submit', async event => {
  event.preventDefault();
  const form = new FormData(event.currentTarget);
  try {
    await submitJson('/api/categories', {
      name: form.get('name'),
      nature: form.get('nature'),
      color: form.get('color') || null
    });
    event.currentTarget.reset();
  } catch (error) {
    showToast(error.message);
  }
});

els.incomeForm.addEventListener('submit', async event => {
  event.preventDefault();
  const form = new FormData(event.currentTarget);
  try {
    await submitJson('/api/incomes', {
      description: form.get('description'),
      amount: Number(form.get('amount')),
      date: form.get('date'),
      categoryId: Number(form.get('categoryId')),
      source: form.get('source') || null
    });
    event.currentTarget.reset();
  } catch (error) {
    showToast(error.message);
  }
});

els.expenseForm.addEventListener('submit', async event => {
  event.preventDefault();
  const form = new FormData(event.currentTarget);
  try {
    await submitJson('/api/expenses', {
      description: form.get('description'),
      amount: Number(form.get('amount')),
      date: form.get('date'),
      categoryId: Number(form.get('categoryId')),
      paymentMethod: form.get('paymentMethod') || null,
      recurring: form.get('recurring') === 'on'
    });
    event.currentTarget.reset();
  } catch (error) {
    showToast(error.message);
  }
});

els.goalForm.addEventListener('submit', async event => {
  event.preventDefault();
  const form = new FormData(event.currentTarget);
  try {
    await submitJson('/api/goals', {
      name: form.get('name'),
      targetAmount: Number(form.get('targetAmount')),
      currentAmount: Number(form.get('currentAmount')),
      deadline: form.get('deadline'),
      status: form.get('status'),
      notes: form.get('notes') || null
    });
    event.currentTarget.reset();
  } catch (error) {
    showToast(error.message);
  }
});

(async function init() {
  renderAuth();
  try {
    if (state.auth.token) {
      await loadDashboard();
      showToast('Sessão restaurada.');
    }
  } catch (error) {
    console.error(error);
    showToast(error.message || 'Falha ao carregar o painel.');
  }
})();
