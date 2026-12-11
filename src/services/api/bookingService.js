
import { apiRequest } from './apiClient.js';

const resource = '/bookings';

function buildRentalQuery({
  vehicleId,
  pickupLocation,
  pickupDateTime,
  returnDateTime
}) {
  const query = new URLSearchParams({
    vehicleId: String(vehicleId),
    pickupLocation,
    pickupDateTime,
    returnDateTime
  });

  return query.toString();
}

export const bookingService = {
  // Check live vehicle availability.
  checkAvailability: (rental, options = {}) =>
    apiRequest(
      `/vehicles/availability?${buildRentalQuery(rental)}`,
      options
    ),

  // Get rental price calculated by the backend.
  getQuote: (rental, options = {}) =>
    apiRequest(
      `/bookings/quote?${buildRentalQuery(rental)}`,
      options
    ),

  // Create a booking in the database.
  create: (booking, { idempotencyKey, ...options } = {}) =>
    apiRequest(resource, {
      ...options,
      method: 'POST',
      body: booking,
      headers: idempotencyKey
        ? { 'Idempotency-Key': idempotencyKey }
        : {}
    }),

  list: ({ status, customerId, signal } = {}) => {
    const query = new URLSearchParams();

    if (status) query.set('bookingStatus', status);
    if (customerId) query.set('customerId', customerId);

    const queryString = query.toString();

    return apiRequest(
      `${resource}${queryString ? `?${queryString}` : ''}`,
      { signal }
    );
  },

  get: (bookingId, options) =>
    apiRequest(
      `${resource}/${encodeURIComponent(bookingId)}`,
      options
    ),

  updateStatus: (bookingId, bookingStatus, options) =>
    apiRequest(
      `${resource}/${encodeURIComponent(bookingId)}/status`,
      {
        ...options,
        method: 'PATCH',
        body: { bookingStatus }
      }
    ),

  cancel: (bookingId, options) =>
    apiRequest(
      `${resource}/${encodeURIComponent(bookingId)}/cancellation`,
      {
        ...options,
        method: 'POST'
      }
    )
};
