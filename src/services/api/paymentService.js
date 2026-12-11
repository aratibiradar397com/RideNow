import { apiRequest } from './apiClient.js';

export const paymentService = {
  createIntent: (bookingId, paymentMethod, options) => apiRequest('/payments/intents', {
    ...options,
    method: 'POST',
    body: { bookingId, paymentMethod }
  }),
  get: (paymentId, options) => apiRequest(`/payments/${encodeURIComponent(paymentId)}`, options),
  refund: (paymentId, amount, options) => apiRequest(`/payments/${encodeURIComponent(paymentId)}/refunds`, {
    ...options,
    method: 'POST',
    body: amount === undefined ? {} : { amount }
  })
};
