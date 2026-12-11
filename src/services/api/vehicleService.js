import { apiRequest } from './apiClient.js';

const resource = '/vehicles';

export const vehicleService = {
  list: ({ location, category, fuelType, availabilityStatus, signal } = {}) => {
    const query = new URLSearchParams();
    if (location) query.set('location', location);
    if (category) query.set('category', category);
    if (fuelType) query.set('fuelType', fuelType);
    if (availabilityStatus) query.set('availabilityStatus', availabilityStatus);
    const queryString = query.toString();
    return apiRequest(`${resource}${queryString ? `?${queryString}` : ''}`, { signal });
  },
  get: (vehicleId, options) => apiRequest(`${resource}/${encodeURIComponent(vehicleId)}`, options),
  create: (vehicle, options) => apiRequest(resource, { ...options, method: 'POST', body: vehicle }),
  update: (vehicleId, vehicle, options) => apiRequest(`${resource}/${encodeURIComponent(vehicleId)}`, { ...options, method: 'PUT', body: vehicle }),
  updateAvailability: (vehicleId, availabilityStatus, options) => apiRequest(`${resource}/${encodeURIComponent(vehicleId)}/availability`, {
    ...options,
    method: 'PATCH',
    body: { availabilityStatus }
  })
};
