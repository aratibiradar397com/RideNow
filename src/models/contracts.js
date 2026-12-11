export const VEHICLE_CATEGORIES = ['BIKE', 'SCOOTER'];
export const FUEL_TYPES = ['PETROL', 'ELECTRIC'];
export const VEHICLE_AVAILABILITY = ['AVAILABLE', 'RENTED', 'MAINTENANCE'];
export const BOOKING_STATUSES = ['PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED'];
export const PAYMENT_STATUSES = ['PENDING', 'PAID', 'FAILED', 'REFUNDED'];
export const CUSTOMER_STATUSES = ['ACTIVE', 'INACTIVE', 'SUSPENDED'];

export const RENTAL_RULES = Object.freeze({
  pricingBasis: 'HOURLY',
  billStartedHours: true,
  enforceDailyRentalCap: true,
  sameBranchReturn: true,
  returnGracePeriodMinutes: 15,
  freeCancellationBeforePickupHours: 12,
  depositIsRefundableAndSeparate: true
});

export function normalizeCustomer(record) {
  if (!record || record.customerId == null || !record.fullName || !record.email || !record.phoneNumber || !record.accountStatus || !record.registrationDate) {
    throw new Error('Customer data does not match the RideNow customer contract.');
  }
  const customer = {
    customerId: String(record.customerId),
    fullName: String(record.fullName),
    email: String(record.email),
    phoneNumber: String(record.phoneNumber),
    accountStatus: String(record.accountStatus).toUpperCase(),
    registrationDate: String(record.registrationDate).slice(0, 10)
  };
  if (!customer.customerId || !customer.fullName || !customer.email || !customer.phoneNumber
    || !CUSTOMER_STATUSES.includes(customer.accountStatus)
    || !/^\d{4}-\d{2}-\d{2}$/.test(customer.registrationDate)) {
    throw new Error('Customer data does not match the RideNow customer contract.');
  }
  return customer;
}

export function normalizeVehicle(record) {
  const vehicleId = String(record.vehicleId ?? record.id);
  const oldType = String(record.type ?? '');
  const oldCategory = String(record.category ?? '');
  const dailyCap = record.dailyRentalCap ?? Number.parseInt(String(record.samplePrice ?? '').replace(/[^\d]/g, ''), 10) ?? 0;
  const legacyAvailability = record.adminStatus ?? record.sampleAvailability;
  const availabilityStatus = record.availabilityStatus
    ?? (legacyAvailability === 'Unavailable' || legacyAvailability === 'Rented' ? 'RENTED'
      : legacyAvailability === 'Maintenance' ? 'MAINTENANCE' : 'AVAILABLE');
  const legacyCategory = oldCategory.includes('Scooter') || oldType.includes('Scooter') ? 'SCOOTER' : 'BIKE';
  const fuelType = record.fuelType ?? record.energy ?? (oldCategory.includes('Electric') || oldType.includes('Electric') ? 'ELECTRIC' : 'PETROL');
  const firstSpace = String(record.vehicleName ?? record.name ?? '').trim().indexOf(' ');
  const name = String(record.vehicleName ?? record.name ?? '').trim();
  const legacyBrand = firstSpace > 0 ? name.slice(0, firstSpace) : name;
  const legacyModel = firstSpace > 0 ? name.slice(firstSpace + 1) : name;
  const existingImages = record.images ?? (record.image ? [{ url: record.image, altText: record.imageAlt ?? `Sample image of ${name}` }] : []);
  const rawSpecifications = record.specifications ?? record.sampleSpecs ?? (record.highlights || []).map(value => ({ name: value, value }));
  const specifications = rawSpecifications.map(specification => ({
    name: specification.name ?? specification.label ?? String(specification),
    value: specification.value ?? ''
  }));

  return {
    vehicleId,
    vehicleName: name,
    brand: record.brand ?? legacyBrand,
    model: record.model ?? legacyModel,
    category: VEHICLE_CATEGORIES.includes(record.category) ? record.category : legacyCategory,
    fuelType: FUEL_TYPES.includes(fuelType) ? fuelType : String(fuelType).toUpperCase(),
    registrationNumber: record.registrationNumber ?? `DEMO-${vehicleId}`,
    description: record.description ?? record.sampleDescription ?? '',
    specifications,
    pricePerHour: Number(record.pricePerHour ?? Math.max(1, Math.ceil(Number(dailyCap || 0) / 24))),
    dailyRentalCap: Number(dailyCap || 0),
    depositAmount: Number(record.depositAmount ?? 2000),
    locationBranch: record.locationBranch ?? record.sampleLocation ?? '',
    availabilityStatus: VEHICLE_AVAILABILITY.includes(availabilityStatus) ? availabilityStatus : 'AVAILABLE',
    images: existingImages.map(image => typeof image === 'string'
      ? { url: image, altText: `Sample image of ${name}` }
      : { url: image.url, altText: image.altText ?? `Sample image of ${name}` })
  };
}

export function getVehiclePrimaryImage(vehicle) {
  return vehicle.images[0] ?? { url: '', altText: `Image of ${vehicle.vehicleName}` };
}

export function formatVehicleDailyCap(vehicle) {
  return `₹${vehicle.dailyRentalCap.toLocaleString('en-IN')} / day`;
}

export function getVehicleAvailabilityLabel(status) {
  return status === 'RENTED' ? 'Rented'
    : status === 'MAINTENANCE' ? 'Maintenance' : 'Available';
}

export function getVehicleDisplayType(vehicle) {
  return `${vehicle.fuelType === 'ELECTRIC' ? 'Electric' : 'Petrol'} · ${vehicle.category === 'SCOOTER' ? 'Scooter' : 'Motorcycle'}`;
}

export function toBookingContract({ bookingId, customerId = null, vehicleId, pickupLocation, pickupDateTime, returnDateTime, rentalAmount, depositAmount, paymentStatus = 'PENDING', bookingStatus = 'PENDING', createdAt = new Date().toISOString() }) {
  const pickup = new Date(pickupDateTime);
  const returned = new Date(returnDateTime);
  const elapsedHours = (returned.getTime() - pickup.getTime()) / 3_600_000;

  return {
    bookingId: String(bookingId),
    customerId,
    vehicleId: String(vehicleId),
    pickupLocation,
    pickupDateTime: pickup.toISOString(),
    returnDateTime: returned.toISOString(),
    rentalDuration: {
      hours: elapsedHours,
      startedHours: Math.ceil(elapsedHours)
    },
    rentalAmount: Number(rentalAmount),
    depositAmount: Number(depositAmount),
    paymentStatus,
    bookingStatus,
    createdAt
  };
}

export function normalizeBooking(record) {
  if (!record || record.bookingId == null || record.vehicleId == null || !record.pickupLocation
    || !record.pickupDateTime || !record.returnDateTime
    || record.rentalAmount == null || record.depositAmount == null) {
    throw new Error('Booking data does not match the RideNow booking contract.');
  }
  const contract = toBookingContract(record);
  if (!contract.bookingId || !contract.vehicleId || !contract.pickupLocation
    || !Number.isFinite(contract.rentalDuration.hours) || contract.rentalDuration.hours <= 0
    || !Number.isFinite(contract.rentalAmount) || contract.rentalAmount < 0
    || !Number.isFinite(contract.depositAmount) || contract.depositAmount < 0
    || !PAYMENT_STATUSES.includes(contract.paymentStatus)
    || !BOOKING_STATUSES.includes(contract.bookingStatus)) {
    throw new Error('Booking data does not match the RideNow booking contract.');
  }
  return contract;
}
