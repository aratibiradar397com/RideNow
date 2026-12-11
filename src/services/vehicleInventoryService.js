
import { apiRequest } from './api/apiClient.js';
import { normalizeVehicle, VEHICLE_AVAILABILITY, VEHICLE_CATEGORIES, FUEL_TYPES } from '../models/contracts.js';

const VEHICLES_KEY = 'ridenow.admin-vehicles';

// Fetch actual vehicles from the Spring Boot backend.
export async function getVehicles(options = {}) {
  const response = await apiRequest('/vehicles', options);

  const vehicles = Array.isArray(response)
    ? response
    : response?.value ?? response?.data ?? [];

  if (!Array.isArray(vehicles)) {
    throw new Error('The vehicle API returned an invalid response.');
  }

  return vehicles.map(normalizeVehicle);
}

// Retain local demo inventory saving for the existing admin dashboard.
// This does not update the backend database.
export function saveVehicles(vehicles) {
  const valid = Array.isArray(vehicles) && vehicles.every(vehicle =>
    vehicle
    && typeof vehicle.vehicleId === 'string'
    && typeof vehicle.vehicleName === 'string'
    && VEHICLE_CATEGORIES.includes(vehicle.category)
    && FUEL_TYPES.includes(vehicle.fuelType)
    && VEHICLE_AVAILABILITY.includes(vehicle.availabilityStatus)
    && Number.isFinite(vehicle.pricePerHour)
    && Number.isFinite(vehicle.dailyRentalCap)
    && Number.isFinite(vehicle.depositAmount)
    && Array.isArray(vehicle.images)
  );

  if (!valid) {
    throw new Error('The vehicle inventory is not valid.');
  }

  localStorage.setItem(VEHICLES_KEY, JSON.stringify(vehicles));
}
