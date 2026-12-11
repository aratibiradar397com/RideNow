import { apiRequest } from './apiClient.js';

const resource = '/customers';

export const customerService = {
  list: (options) => apiRequest(resource, options),
  get: (customerId, options) => apiRequest(`${resource}/${encodeURIComponent(customerId)}`, options),
  create: (customer, options) => apiRequest(resource, { ...options, method: 'POST', body: customer }),
  update: (customerId, customer, options) => apiRequest(`${resource}/${encodeURIComponent(customerId)}`, { ...options, method: 'PUT', body: customer }),
  bookings: (customerId, options) => apiRequest(`${resource}/${encodeURIComponent(customerId)}/bookings`, options)
};
