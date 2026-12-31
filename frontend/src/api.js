const TOKEN_KEY = 'seatsaver_token';
const USER_KEY = 'seatsaver_user';

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || '';
}

export function getStoredUser() {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function saveSession(token, user) {
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(USER_KEY, JSON.stringify(user));
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

export async function apiRequest(path, options = {}) {
  const token = getToken();
  const headers = {
    ...(options.body ? { 'Content-Type': 'application/json' } : {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...options.headers,
  };

  const res = await fetch(path, {
    ...options,
    headers,
  });

  if (options.rawText) {
    if (!res.ok) {
      throw new Error(`Request failed (${res.status})`);
    }
    return res.text();
  }

  let data = null;
  const text = await res.text();
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { message: text };
    }
  }

  if (!res.ok) {
    const msg = data?.message || `Request failed with status ${res.status}`;
    const err = new Error(msg);
    err.status = res.status;
    throw err;
  }

  return data;
}

export const api = {
  health: () => apiRequest('/api/health'),
  login: (email, password) =>
    apiRequest('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    }),
  register: (payload) =>
    apiRequest('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  me: () => apiRequest('/api/auth/me'),

  getFloors: (date) => apiRequest(`/api/floors?date=${encodeURIComponent(date)}`),
  getDesks: (date, floorId) =>
    apiRequest(`/api/desks/availability?date=${encodeURIComponent(date)}${floorId ? `&floorId=${floorId}` : ''}`),

  createBooking: (payload) =>
    apiRequest('/api/bookings', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  getMyBookings: () => apiRequest('/api/bookings/my'),
  checkIn: (id) => apiRequest(`/api/bookings/${id}/check-in`, { method: 'POST' }),
  cancelBooking: (id) => apiRequest(`/api/bookings/${id}/cancel`, { method: 'POST' }),
  simulateOverdue: (id) => apiRequest(`/api/bookings/${id}/simulate-overdue`, { method: 'POST' }),
  triggerAutoCancel: () => apiRequest('/api/bookings/trigger-auto-cancel', { method: 'POST' }),

  getManagerSummary: (date) => apiRequest(`/api/manager/daily-summary?date=${encodeURIComponent(date)}`),
  updateFloorPlan: (payload) =>
    apiRequest('/api/manager/floor-plans', {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  getMonthlyReport: (year, month) =>
    apiRequest(`/api/admin/monthly-report?year=${year}&month=${month}`),
  downloadMonthlyCsv: async (year, month) => {
    const csv = await apiRequest(`/api/admin/monthly-report/csv?year=${year}&month=${month}`, {
      rawText: true,
    });
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `SeatSaver_Report_${year}_${String(month).padStart(2, '0')}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  },
  getCostConfig: () => apiRequest('/api/admin/cost-config'),
  updateCostConfig: (payload) =>
    apiRequest('/api/admin/cost-config', {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
};

export function todayISO() {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export function formatMoney(amount, symbol = '₹') {
  const n = Math.round(Number(amount || 0));
  return `${symbol}${n.toLocaleString('en-IN')}`;
}
