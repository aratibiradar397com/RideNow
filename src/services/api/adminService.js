import { apiRequest } from './apiClient.js';

export const adminService = {
  overview: (options) => apiRequest('/admin/dashboard/overview', options),
  analytics: ({ from, to, interval, signal } = {}) => {
    const query = new URLSearchParams();
    if (from) query.set('from', from);
    if (to) query.set('to', to);
    if (interval) query.set('interval', interval);
    const queryString = query.toString();
    return apiRequest(`/admin/analytics${queryString ? `?${queryString}` : ''}`, { signal });
  }
};
