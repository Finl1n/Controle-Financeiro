import React, { useEffect, useMemo, useState } from 'react';
import { Navigate, Route, Routes, useNavigate } from 'react-router-dom';

const API_BASE = import.meta.env.VITE_API_BASE_URL || '';
const TOKEN_KEY = 'financas_token';
const USER_KEY = 'financas_username';
const ROLE_KEY = 'financas_role';

const money = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const dateFmt = new Intl.DateTimeFormat('pt-BR');

function readSession() {
  return {
    token: localStorage.getItem(TOKEN_KEY) || '',
    username: localStorage.getItem(USER_KEY) || '',
    role: localStorage.getItem(ROLE_KEY) || ''
  };
}

async function apiFetch(path, { token, ...options } = {}) {
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  if (token) headers.Authorization = `Bearer ${token}`;
  const response = await fetch(`${API_BASE}${path}`, { ...options, headers });
  if (response.status === 401) {
    throw new Error('UNAUTHORIZED');
  }
  if (!response.ok) {
    let payload = {};
    try {
      payload = await response.json();
    } catch {
      // ignore
    }
    throw new Error(payload.message || 'Falha na requisição');
  }
  if (response.status === 204) return null;
  const contentType = response.headers.get('content-type') || '';
  if (contentType.includes('application/json')) {
    return response.json();
  }
  return response.blob();
}

function ProtectedRoute({ session, children }) {
  if (!session.token) {
    return <Navigate to="/login" replace />;
  }
  return children;
}

function LoginPage({ onLogin }) {
  const navigate = useNavigate();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  async function handleSubmit(event) {
    event.preventDefault();
    setLoading(true);
    setError('');
    const form = new FormData(event.currentTarget);
    try {
      await onLogin(String(form.get('username')), String(form.get('password')));
      navigate('/app', { replace: true });
    } catch (err) {
      setError(err.message === 'UNAUTHORIZED' ? 'Credenciais inválidas.' : err.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="page page-login">
      <section className="login-card">
        <p className="eyebrow">Sistema financeiro</p>
        <h1>Entrar no dashboard</h1>
        <p className="muted">Use o usuário inicial <strong>admin</strong> e a senha <strong>admin123</strong>.</p>
        <form onSubmit={handleSubmit} className="stack">
          <label>
            Usuário
            <input name="username" defaultValue="admin" required />
          </label>
          <label>
            Senha
            <input name="password" type="password" defaultValue="admin123" required />
          </label>
          {error ? <div className="error">{error}</div> : null}
          <button className="btn btn-primary" disabled={loading} type="submit">
            {loading ? 'Entrando...' : 'Entrar'}
          </button>
        </form>
      </section>
    </main>
  );
}

function DashboardPage({ session, onLogout }) {
  const [month, setMonth] = useState(new Date().toISOString().slice(0, 7));
  const [categoryId, setCategoryId] = useState('');
  const [search, setSearch] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [recurring, setRecurring] = useState('');
  const [categories, setCategories] = useState([]);
  const [dashboard, setDashboard] = useState(null);
  const [report, setReport] = useState(null);
  const [incomes, setIncomes] = useState([]);
  const [expenses, setExpenses] = useState([]);
  const [goals, setGoals] = useState([]);
  const [message, setMessage] = useState('');
  const [editingCategory, setEditingCategory] = useState(null);
  const [editingIncome, setEditingIncome] = useState(null);
  const [editingExpense, setEditingExpense] = useState(null);
  const [editingGoal, setEditingGoal] = useState(null);

  const monthLabel = useMemo(() => {
    const [year, monthNumber] = month.split('-').map(Number);
    const label = new Date(year, monthNumber - 1, 1).toLocaleDateString('pt-BR', { month: 'long', year: 'numeric' });
    return label.charAt(0).toUpperCase() + label.slice(1);
  }, [month]);

  async function loadData() {
    const params = new URLSearchParams({ month });
    if (categoryId) params.set('categoryId', categoryId);
    const listParams = new URLSearchParams({ month });
    if (categoryId) listParams.set('categoryId', categoryId);
    if (search) listParams.set('search', search);
    if (startDate) listParams.set('startDate', startDate);
    if (endDate) listParams.set('endDate', endDate);
    if (recurring) listParams.set('recurring', recurring);

    const [dashboardResult, reportResult, categoriesResult, incomesResult, expensesResult, goalsResult] = await Promise.all([
      apiFetch(`/api/dashboard/summary?${params.toString()}`, { token: session.token }),
      apiFetch(`/api/reports/monthly?${params.toString()}`, { token: session.token }),
      apiFetch('/api/categories', { token: session.token }),
      apiFetch(`/api/incomes?${listParams.toString()}`, { token: session.token }),
      apiFetch(`/api/expenses?${listParams.toString()}`, { token: session.token }),
      apiFetch('/api/goals', { token: session.token })
    ]);

    setDashboard(dashboardResult);
    setReport(reportResult);
    setCategories(categoriesResult);
    setIncomes(incomesResult);
    setExpenses(expensesResult);
    setGoals(goalsResult);
  }

  useEffect(() => {
    loadData().catch(err => setMessage(err.message === 'UNAUTHORIZED' ? 'Sua sessão expirou.' : err.message));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [month, categoryId, search, startDate, endDate, recurring]);

  function categoryName(id) {
    return categories.find(item => String(item.id) === String(id))?.name || `#${id}`;
  }

  function format(value) {
    return money.format(Number(value || 0));
  }

  function date(value) {
    return value ? dateFmt.format(new Date(`${value}T00:00:00`)) : '-';
  }

  async function createRecord(path, payload, reset) {
    await apiFetch(path, {
      token: session.token,
      method: 'POST',
      body: JSON.stringify(payload)
    });
    reset?.();
    setMessage('Registro salvo com sucesso.');
    await loadData();
  }

  async function updateRecord(path, payload, reset) {
    await apiFetch(path, {
      token: session.token,
      method: 'PUT',
      body: JSON.stringify(payload)
    });
    reset?.();
    setMessage('Registro atualizado com sucesso.');
    await loadData();
  }

  async function deleteRecord(path) {
    if (!window.confirm('Tem certeza que deseja excluir este registro?')) {
      return;
    }
    await apiFetch(path, {
      token: session.token,
      method: 'DELETE'
    });
    setMessage('Registro excluído com sucesso.');
    await loadData();
  }

  async function download(kind) {
    const params = new URLSearchParams({ month });
    if (categoryId) params.set('categoryId', categoryId);
    const blob = await apiFetch(`/api/reports/export/monthly.${kind}?${params.toString()}`, { token: session.token });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = `relatorio-${month}.${kind}`;
    anchor.click();
    URL.revokeObjectURL(url);
  }

  return (
    <main className="page">
      <header className="hero">
        <div>
          <p className="eyebrow">Finanças pessoais e do negócio</p>
          <h1>Controle financeiro com receitas, despesas, metas e relatórios mensais.</h1>
          <p className="muted">Sessão ativa: <strong>{session.username}</strong> ({session.role || 'USER'})</p>
        </div>
        <div className="auth-card">
          <div>
            <div className="muted">Mês atual</div>
            <strong>{monthLabel}</strong>
          </div>
          <button className="btn btn-ghost" type="button" onClick={onLogout}>Sair</button>
        </div>
      </header>

      <section className="panel">
        <div className="section-head">
          <h2>Filtros e exportação</h2>
          <span className="muted">O mesmo recorte vale para listas, relatórios e exportações</span>
        </div>
        <div className="filters-grid">
          <label>Mês<input type="month" value={month} onChange={e => setMonth(e.target.value)} /></label>
          <label>Categoria
            <select value={categoryId} onChange={e => setCategoryId(e.target.value)}>
              <option value="">Todas</option>
              {categories.map(category => (
                <option key={category.id} value={category.id}>{category.name}</option>
              ))}
            </select>
          </label>
          <label>Busca<input value={search} onChange={e => setSearch(e.target.value)} placeholder="Descrição, origem..." /></label>
          <label>Data inicial<input type="date" value={startDate} onChange={e => setStartDate(e.target.value)} /></label>
          <label>Data final<input type="date" value={endDate} onChange={e => setEndDate(e.target.value)} /></label>
          <label>Recorrente
            <select value={recurring} onChange={e => setRecurring(e.target.value)}>
              <option value="">Todos</option>
              <option value="true">Somente recorrentes</option>
              <option value="false">Somente avulsos</option>
            </select>
          </label>
        </div>
        <div className="toolbar">
          <button className="btn btn-primary" type="button" onClick={loadData}>Atualizar painel</button>
          <button className="btn btn-secondary" type="button" onClick={() => download('pdf')}>Exportar PDF</button>
          <button className="btn btn-secondary" type="button" onClick={() => download('xlsx')}>Exportar Excel</button>
        </div>
        {message ? <div className="notice">{message}</div> : null}
      </section>

      {dashboard ? (
        <>
          <section className="grid cards">
            <StatCard label="Receitas" value={format(dashboard.totalRevenue)} hint={`Mês ${dashboard.month}`} />
            <StatCard label="Despesas" value={format(dashboard.totalExpense)} hint="Total gasto no período" />
            <StatCard label="Saldo" value={format(dashboard.balance)} hint={`${Number(dashboard.savingsRate).toFixed(2)}% de taxa de poupança`} />
            <StatCard label="Categorias" value={categories.length} hint="Receitas e despesas cadastradas" />
            <StatCard label="Metas ativas" value={goals.filter(goal => goal.status === 'ATIVA').length} hint="Acompanhamento em andamento" />
          </section>

          <section className="panel">
            <div className="section-head">
              <h2>Evolução dos últimos meses</h2>
            </div>
            <div className="history-chart">
              {dashboard.monthlyHistory.map(item => (
                <div className="month-bar" key={item.month}>
                  <strong>{item.month}</strong>
                  <div><span className="muted">Receita</span><div className="bar-track"><div className="bar-fill revenue" style={{ width: `${pct(item.revenue, dashboard.totalRevenue)}%` }} /></div></div>
                  <div><span className="muted">Despesa</span><div className="bar-track"><div className="bar-fill expense" style={{ width: `${pct(item.expense, dashboard.totalRevenue)}%` }} /></div></div>
                  <div><span className="muted">Saldo</span><div className="bar-track"><div className="bar-fill balance" style={{ width: `${pct(Math.abs(item.balance), dashboard.totalRevenue)}%` }} /></div></div>
                </div>
              ))}
            </div>
          </section>

          <section className="panel split">
            <div>
              <h3>Receitas por categoria</h3>
              <CategoryBars items={report?.revenueByCategory || []} />
            </div>
            <div>
              <h3>Despesas por categoria</h3>
              <CategoryBars items={report?.expenseByCategory || []} />
            </div>
          </section>

          <section className="panel grid forms-grid">
            <QuickForm
              key={`category-${editingCategory?.id || 'new'}`}
              title="Nova categoria"
              onSubmit={form => {
                const payload = {
                  name: form.get('name'),
                  nature: form.get('nature'),
                  color: form.get('color') || null
                };
                return editingCategory
                  ? updateRecord(`/api/categories/${editingCategory.id}`, payload, () => setEditingCategory(null))
                  : createRecord('/api/categories', payload, () => setEditingCategory(null));
              }}
              submitLabel={editingCategory ? 'Atualizar' : 'Salvar'}
              onCancel={editingCategory ? () => setEditingCategory(null) : null}
              initialValues={editingCategory || {}}
              fields={[
                { name: 'name', label: 'Nome', type: 'text', required: true },
                { name: 'nature', label: 'Tipo', type: 'select', options: ['RECEITA', 'DESPESA'] },
                { name: 'color', label: 'Cor', type: 'text' }
              ]}
            />
            <QuickForm
              key={`income-${editingIncome?.id || 'new'}`}
              title="Nova receita"
              onSubmit={form => {
                const payload = {
                  description: form.get('description'),
                  amount: Number(form.get('amount')),
                  date: form.get('date'),
                  categoryId: Number(form.get('categoryId')),
                  source: form.get('source') || null
                };
                return editingIncome
                  ? updateRecord(`/api/incomes/${editingIncome.id}`, payload, () => setEditingIncome(null))
                  : createRecord('/api/incomes', payload, () => setEditingIncome(null));
              }}
              submitLabel={editingIncome ? 'Atualizar' : 'Salvar'}
              onCancel={editingIncome ? () => setEditingIncome(null) : null}
              initialValues={editingIncome || {}}
              fields={[
                { name: 'description', label: 'Descrição', type: 'text', required: true },
                { name: 'amount', label: 'Valor', type: 'number', step: '0.01', required: true },
                { name: 'date', label: 'Data', type: 'date', required: true },
                { name: 'categoryId', label: 'Categoria', type: 'select', options: categories.filter(c => c.nature === 'RECEITA').map(c => ({ value: c.id, label: c.name })) },
                { name: 'source', label: 'Origem', type: 'text' }
              ]}
            />
            <QuickForm
              key={`expense-${editingExpense?.id || 'new'}`}
              title="Nova despesa"
              onSubmit={form => {
                const payload = {
                  description: form.get('description'),
                  amount: Number(form.get('amount')),
                  date: form.get('date'),
                  categoryId: Number(form.get('categoryId')),
                  paymentMethod: form.get('paymentMethod') || null,
                  recurring: form.get('recurring') === 'on'
                };
                return editingExpense
                  ? updateRecord(`/api/expenses/${editingExpense.id}`, payload, () => setEditingExpense(null))
                  : createRecord('/api/expenses', payload, () => setEditingExpense(null));
              }}
              submitLabel={editingExpense ? 'Atualizar' : 'Salvar'}
              onCancel={editingExpense ? () => setEditingExpense(null) : null}
              initialValues={editingExpense || {}}
              fields={[
                { name: 'description', label: 'Descrição', type: 'text', required: true },
                { name: 'amount', label: 'Valor', type: 'number', step: '0.01', required: true },
                { name: 'date', label: 'Data', type: 'date', required: true },
                { name: 'categoryId', label: 'Categoria', type: 'select', options: categories.filter(c => c.nature === 'DESPESA').map(c => ({ value: c.id, label: c.name })) },
                { name: 'paymentMethod', label: 'Pagamento', type: 'text' }
              ]}
              checkbox={{ name: 'recurring', label: 'Recorrente' }}
            />
            <QuickForm
              key={`goal-${editingGoal?.id || 'new'}`}
              title="Nova meta"
              onSubmit={form => {
                const payload = {
                  name: form.get('name'),
                  targetAmount: Number(form.get('targetAmount')),
                  currentAmount: Number(form.get('currentAmount')),
                  deadline: form.get('deadline'),
                  status: form.get('status'),
                  notes: form.get('notes') || null
                };
                return editingGoal
                  ? updateRecord(`/api/goals/${editingGoal.id}`, payload, () => setEditingGoal(null))
                  : createRecord('/api/goals', payload, () => setEditingGoal(null));
              }}
              submitLabel={editingGoal ? 'Atualizar' : 'Salvar'}
              onCancel={editingGoal ? () => setEditingGoal(null) : null}
              initialValues={editingGoal || {}}
              fields={[
                { name: 'name', label: 'Nome', type: 'text', required: true },
                { name: 'targetAmount', label: 'Valor alvo', type: 'number', step: '0.01', required: true },
                { name: 'currentAmount', label: 'Valor atual', type: 'number', step: '0.01', required: true },
                { name: 'deadline', label: 'Prazo', type: 'date', required: true },
                { name: 'status', label: 'Status', type: 'select', options: ['ATIVA', 'CONCLUIDA', 'PAUSADA'] },
                { name: 'notes', label: 'Observações', type: 'textarea' }
              ]}
            />
          </section>

          <section className="panel tables-grid">
            <TableSection
              title="Receitas"
              items={incomes}
              columns={[
                { label: 'Descri��o', sortable: true, value: item => item.description },
                { label: 'Valor', sortable: true, sortValue: item => Number(item.amount || 0), value: item => format(item.amount) },
                { label: 'Data', sortable: true, sortValue: item => item.date, value: item => date(item.date) },
                { label: 'Categoria', sortable: true, value: item => item.categoryName || categoryName(item.categoryId) },
                { label: 'Origem', sortable: true, value: item => item.source || '-' },
                {
                  label: 'A��es',
                  value: item => actionButtons(
                    () => setEditingIncome({
                      ...item,
                      date: item.date
                    }),
                    () => deleteRecord(`/api/incomes/${item.id}`)
                  )
                }
              ]}
            />
            <TableSection
              title="Despesas"
              items={expenses}
              columns={[
                { label: 'Descri��o', sortable: true, value: item => item.description },
                { label: 'Valor', sortable: true, sortValue: item => Number(item.amount || 0), value: item => format(item.amount) },
                { label: 'Data', sortable: true, sortValue: item => item.date, value: item => date(item.date) },
                { label: 'Categoria', sortable: true, value: item => item.categoryName || categoryName(item.categoryId) },
                { label: 'Pagamento', sortable: true, value: item => `${item.paymentMethod || '-'}${item.recurring ? ' - recorrente' : ''}` },
                {
                  label: 'A��es',
                  value: item => actionButtons(
                    () => setEditingExpense({
                      ...item,
                      date: item.date
                    }),
                    () => deleteRecord(`/api/expenses/${item.id}`)
                  )
                }
              ]}
            />
            <TableSection
              title="Metas"
              items={goals}
              columns={[
                { label: 'Meta', sortable: true, value: item => item.name },
                {
                  label: 'Progresso',
                  sortable: true,
                  sortValue: item => Number(item.progressPercent || 0),
                  value: item => `${format(item.currentAmount)} / ${format(item.targetAmount)} (${Number(item.progressPercent || 0).toFixed(1)}%)`
                },
                { label: 'Prazo', sortable: true, sortValue: item => item.deadline, value: item => date(item.deadline) },
                { label: 'Status', sortable: true, value: item => item.status },
                {
                  label: 'A��es',
                  value: item => actionButtons(
                    () => setEditingGoal({
                      ...item,
                      deadline: item.deadline
                    }),
                    () => deleteRecord(`/api/goals/${item.id}`)
                  )
                }
              ]}
            />
            <TableSection
              title="Categorias"
              items={categories}
              columns={[
                { label: 'Nome', sortable: true, value: item => item.name },
                { label: 'Tipo', sortable: true, value: item => item.nature },
                { label: 'Cor', sortable: true, value: item => item.color },
                {
                  label: 'A��es',
                  value: item => actionButtons(
                    () => setEditingCategory({ ...item }),
                    () => deleteRecord(`/api/categories/${item.id}`)
                  )
                }
              ]}
            />
          </section>
        </>
      ) : null}
    </main>
  );
}

function StatCard({ label, value, hint }) {
  return (
    <article className="stat">
      <div className="label">{label}</div>
      <div className="value">{value}</div>
      <div className="hint">{hint}</div>
    </article>
  );
}

function pct(value, max) {
  if (!max) return 0;
  return Math.min(100, Math.max(0, (Number(value || 0) / Number(max || 1)) * 100));
}

function CategoryBars({ items }) {
  const total = items.reduce((sum, item) => sum + Number(item.amount || 0), 0) || 1;
  if (!items.length) return <p className="muted">Sem dados para este mês.</p>;
  return (
    <div className="category-bars">
      {items.map(item => (
        <div className="category-item" key={`${item.categoryName}-${item.amount}`}>
          <div className="category-row">
            <span>{item.categoryName}</span>
            <span>{money.format(Number(item.amount || 0))}</span>
          </div>
          <div className="category-track">
            <div className="category-fill" style={{ width: `${pct(item.amount, total)}%`, background: item.color || '#60a5fa' }} />
          </div>
        </div>
      ))}
    </div>
  );
}

function actionButtons(onEdit, onDelete) {
  return (
    <div className="action-group">
      <button className="btn btn-mini" type="button" onClick={onEdit}>Editar</button>
      <button className="btn btn-mini danger" type="button" onClick={onDelete}>Excluir</button>
    </div>
  );
}

function parseTableDate(value) {
  if (!value) return Number.NEGATIVE_INFINITY;
  const parsed = new Date(value);
  return Number.isNaN(parsed.getTime()) ? Number.NEGATIVE_INFINITY : parsed.getTime();
}

function compareValues(left, right) {
  const a = left ?? '';
  const b = right ?? '';

  const aNumber = Number(a);
  const bNumber = Number(b);
  if (a !== '' && b !== '' && !Number.isNaN(aNumber) && !Number.isNaN(bNumber)) {
    return aNumber - bNumber;
  }

  const aDate = parseTableDate(a);
  const bDate = parseTableDate(b);
  if (aDate !== Number.NEGATIVE_INFINITY || bDate !== Number.NEGATIVE_INFINITY) {
    return aDate - bDate;
  }

  return String(a).localeCompare(String(b), 'pt-BR', { sensitivity: 'base', numeric: true });
}

function TableSection({ title, columns, items }) {
  const [sortState, setSortState] = useState({ key: '', direction: 'asc' });
  const [page, setPage] = useState(1);
  const pageSize = 5;

  useEffect(() => {
    setPage(1);
  }, [items, sortState.key, sortState.direction]);

  const sortedItems = useMemo(() => {
    const active = columns.find(column => column.label === sortState.key);
    const list = [...items];
    if (!active) return list;

    const getter = active.sortValue || active.value || (item => item[active.key]);
    list.sort((left, right) => {
      const comparison = compareValues(getter(left), getter(right));
      return sortState.direction === 'asc' ? comparison : -comparison;
    });
    return list;
  }, [columns, items, sortState.direction, sortState.key]);

  const totalPages = Math.max(1, Math.ceil(sortedItems.length / pageSize));
  const currentPage = Math.min(page, totalPages);
  const visibleItems = sortedItems.slice((currentPage - 1) * pageSize, currentPage * pageSize);

  const toggleSort = column => {
    if (!column.sortable) return;
    setSortState(current => {
      if (current.key === column.label) {
        return { key: column.label, direction: current.direction === 'asc' ? 'desc' : 'asc' };
      }
      return { key: column.label, direction: 'asc' };
    });
  };

  const getIndicator = column => {
    if (sortState.key !== column.label) return '↕';
    return sortState.direction === 'asc' ? '↑' : '↓';
  };

  return (
    <section className="table-card">
      <div className="table-head">
        <h3>{title}</h3>
        <span className="muted">{sortedItems.length} registro(s)</span>
      </div>
      {items.length ? (
        <table>
          <thead>
            <tr>
              {columns.map(column => (
                <th key={column.label}>
                  {column.sortable ? (
                    <button className="sortable" type="button" onClick={() => toggleSort(column)}>
                      <span>{column.label}</span>
                      <span className="sort-indicator">{getIndicator(column)}</span>
                    </button>
                  ) : (
                    column.label
                  )}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {visibleItems.map((item, index) => (
              <tr key={item.id || `${title}-${index}`}>
                {columns.map(column => (
                  <td key={column.label}>{column.value ? column.value(item) : '-'}</td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      ) : null}
      {!items.length ? (
        <p className="muted">Nenhum registro encontrado.</p>
      ) : null}
      {items.length > pageSize ? (
        <div className="pagination">
          <button className="btn btn-mini" type="button" onClick={() => setPage(current => Math.max(1, current - 1))} disabled={currentPage === 1}>
            Anterior
          </button>
          <span className="muted">
            Página {currentPage} de {totalPages}
          </span>
          <button className="btn btn-mini" type="button" onClick={() => setPage(current => Math.min(totalPages, current + 1))} disabled={currentPage === totalPages}>
            Próxima
          </button>
        </div>
      ) : null}
    </section>
  );
}

function QuickForm({ title, onSubmit, fields, checkbox, submitLabel = 'Salvar', onCancel = null, initialValues = {} }) {
  const submit = async event => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    await onSubmit(form);
    event.currentTarget.reset();
  };

  return (
    <form className="card-form" onSubmit={submit}>
      <h3>{title}</h3>
      {fields.map(field => (
        <label key={field.name}>
          {field.label}
          {field.type === 'select' ? (
            <select name={field.name} required={field.required} defaultValue={initialValues[field.name] ?? ''}>
              <option value="">Selecione</option>
              {(field.options || []).map(option => {
                if (typeof option === 'string') {
                  return <option key={option} value={option}>{option}</option>;
                }
                return <option key={option.value} value={option.value}>{option.label}</option>;
              })}
            </select>
          ) : field.type === 'textarea' ? (
            <textarea name={field.name} rows="3" defaultValue={initialValues[field.name] ?? ''} />
          ) : (
            <input name={field.name} type={field.type} step={field.step} required={field.required} defaultValue={initialValues[field.name] ?? ''} />
          )}
        </label>
      ))}
      {checkbox ? (
        <label className="checkline">
          <input name={checkbox.name} type="checkbox" defaultChecked={Boolean(initialValues[checkbox.name])} />
          {checkbox.label}
        </label>
      ) : null}
      <div className="form-actions">
        <button className="btn btn-primary" type="submit">{submitLabel}</button>
        {onCancel ? <button className="btn btn-ghost" type="button" onClick={onCancel}>Cancelar</button> : null}
      </div>
    </form>
  );
}

export default function App() {
  const [session, setSession] = useState(readSession());

  async function login(username, password) {
    const response = await apiFetch('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password })
    });
    localStorage.setItem(TOKEN_KEY, response.token);
    localStorage.setItem(USER_KEY, response.username);
    localStorage.setItem(ROLE_KEY, response.role);
    setSession(readSession());
  }

  function logout() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    localStorage.removeItem(ROLE_KEY);
    setSession(readSession());
  }

  return (
    <Routes>
      <Route path="/" element={<Navigate to={session.token ? '/app' : '/login'} replace />} />
      <Route path="/login" element={session.token ? <Navigate to="/app" replace /> : <LoginPage onLogin={login} />} />
      <Route path="/app" element={<ProtectedRoute session={session}><DashboardPage session={session} onLogout={logout} /></ProtectedRoute>} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

