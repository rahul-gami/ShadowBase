const API_BASE = import.meta.env.VITE_API_BASE || 'http://localhost:8081/api';

async function request(path, options = {}) {
  const url = `${API_BASE}${path}`;
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {}),
  };

  try {
    const response = await fetch(url, { ...options, headers });
    if (!response.ok) {
      const errorBody = await response.json().catch(() => ({}));
      const message = errorBody.message || errorBody.error || `HTTP error ${response.status}: ${response.statusText}`;
      const err = new Error(message);
      err.status = response.status;
      err.body = errorBody;
      throw err;
    }
    return response.json();
  } catch (err) {
    if (!err.status) {
      err.isNetworkError = true;
    }
    throw err;
  }
}

export const api = {
  // Environments
  listEnvironments: () => request('/environments'),
  createEnvironment: (name) => request('/environments', {
    method: 'POST',
    body: JSON.stringify({ name }),
  }),
  destroyEnvironment: (id) => request(`/environments/${id}`, {
    method: 'DELETE',
  }),
  executeQuery: (id, sql) => request(`/environments/${id}/execute`, {
    method: 'POST',
    body: JSON.stringify({ sql }),
  }),
  applyMigration: (id, sql) => request(`/environments/${id}/migrate`, {
    method: 'POST',
    body: JSON.stringify({ sql }),
  }),
  analyzeMigration: (id, sql) => request(id ? `/environments/${id}/analyze` : '/environments/analyze', {
    method: 'POST',
    body: JSON.stringify({ sql }),
  }),

  // Replay & Metrics
  getMetrics: (environmentId) => request(`/replay/metrics${environmentId ? `?environmentId=${environmentId}` : ''}`),
  getEvents: (environmentId, limit = 50) => request(`/replay/events?limit=${limit}${environmentId ? `&environmentId=${environmentId}` : ''}`),
  simulateTraffic: (environmentId, count = 10) => request('/replay/simulate', {
    method: 'POST',
    body: JSON.stringify({ environmentId, count }),
  }),
  resetMetrics: (environmentId) => request(`/replay/reset${environmentId ? `?environmentId=${environmentId}` : ''}`, {
    method: 'POST',
  }),

  // System Status
  getSystemStatus: () => request('/status'),
};
