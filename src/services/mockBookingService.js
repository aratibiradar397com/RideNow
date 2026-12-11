import { getVehicles } from './vehicleInventoryService.js';
import { normalizeVehicle, toBookingContract } from '../models/contracts.js';

const DRAFT_KEY = 'ridenow.booking-draft';
const BOOKINGS_KEY = 'ridenow.demo-bookings';
const DEMO_SESSION_KEY = 'ridenow.demo-session';
const SEARCH_DATES_KEY = 'ridenow.search-dates';

function readJson(storage, key, fallback) {
  const value = storage.getItem(key);
  return value === null ? fallback : JSON.parse(value);
}

function toLocalDateInput(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function getSearchRentalDates() {
  return readJson(sessionStorage, SEARCH_DATES_KEY, {
    pickupDate: '',
    pickupTime: '10:00',
    returnDate: '',
    returnTime: '10:00'
  });
}

export function saveSearchRentalDates(dates) {
  sessionStorage.setItem(SEARCH_DATES_KEY, JSON.stringify(dates));
}

export function createBookingDraft(vehicle, location, dates) {
  const pickupDate = new Date();
  pickupDate.setDate(pickupDate.getDate() + 1);
  const returnDate = new Date(pickupDate);
  returnDate.setDate(returnDate.getDate() + 1);
  const pickupTime = dates?.pickupTime || '10:00';
  const returnTime = dates?.returnTime || '10:00';
  const selectedPickup = dates?.pickupDate ? new Date(`${dates.pickupDate}T${pickupTime}:00`) : null;
  const selectedReturn = dates?.returnDate ? new Date(`${dates.returnDate}T${returnTime}:00`) : null;
  const datesAreValid = selectedPickup && selectedReturn
    && selectedPickup.getTime() >= Date.now()
    && selectedReturn.getTime() > selectedPickup.getTime();

  return {
    draftId: `RD-DRAFT-${Date.now()}-${Math.floor(Math.random() * 1_000_000)}`,
    vehicleId: vehicle.vehicleId,
    location: location || vehicle.locationBranch,
    pickupDate: datesAreValid ? dates.pickupDate : toLocalDateInput(pickupDate),
    pickupTime: datesAreValid ? pickupTime : '10:00',
    returnDate: datesAreValid ? dates.returnDate : toLocalDateInput(returnDate),
    returnTime: datesAreValid ? returnTime : '10:00',
    customer: { name: '', email: '', phone: '' }
  };
}

export function getBookingDraft() {
  return readJson(sessionStorage, DRAFT_KEY, null);
}

export function saveBookingDraft(draft) {
  sessionStorage.setItem(DRAFT_KEY, JSON.stringify(draft));
}

export function hasDemoSession() {
  return sessionStorage.getItem(DEMO_SESSION_KEY) === 'true';
}

export function setDemoSession() {
  sessionStorage.setItem(DEMO_SESSION_KEY, 'true');
}

export function getRentalDays(draft) {
  const pickup = new Date(`${draft.pickupDate}T${draft.pickupTime}:00`);
  const returned = new Date(`${draft.returnDate}T${draft.returnTime}:00`);
  const duration = returned.getTime() - pickup.getTime();
  if (!Number.isFinite(duration) || duration <= 0) return 0;
  return Math.max(1, Math.ceil(duration / 86_400_000));
}

export function isValidRentalPeriod(draft) {
  const pickup = new Date(`${draft.pickupDate}T${draft.pickupTime}:00`);
  const returned = new Date(`${draft.returnDate}T${draft.returnTime}:00`);
  return Number.isFinite(pickup.getTime())
    && Number.isFinite(returned.getTime())
    && pickup.getTime() >= Date.now()
    && returned.getTime() > pickup.getTime();
}

export function getPriceBreakdown(vehicle, draft) {
  const dailyRate = vehicle.dailyRentalCap;
  const rentalDays = getRentalDays(draft);
  const rentalSubtotal = dailyRate * rentalDays;
  const serviceFee = 49;
  const estimatedTax = Math.round(rentalSubtotal * 0.18);
  const sampleDeposit = vehicle.depositAmount;

  return {
    dailyRate,
    rentalDays,
    rentalSubtotal,
    serviceFee,
    estimatedTax,
    sampleDeposit,
    total: rentalSubtotal + serviceFee + estimatedTax + sampleDeposit
  };
}

export function getDemoBookings() {
  const bookings = readJson(localStorage, BOOKINGS_KEY, []);
  if (!Array.isArray(bookings)) {
    throw new Error('Saved demo bookings are in an unreadable format.');
  }
  return bookings;
}

export function saveDemoBooking(booking) {
  const bookings = getDemoBookings();
  const existingBooking = bookings.find(item => (item.draftId ?? item.draft?.draftId) === booking.draft.draftId);
  if (existingBooking) return existingBooking;

  const pickupDateTime = `${booking.draft.pickupDate}T${booking.draft.pickupTime}:00`;
  const returnDateTime = `${booking.draft.returnDate}T${booking.draft.returnTime}:00`;
  const contract = toBookingContract({
    bookingId: `RN-DEMO-${Date.now()}-${Math.floor(Math.random() * 1000)}`,
    vehicleId: booking.vehicle.vehicleId,
    pickupLocation: booking.draft.location,
    pickupDateTime,
    returnDateTime,
    rentalAmount: booking.price.rentalSubtotal,
    depositAmount: booking.price.sampleDeposit
  });
  const savedBooking = {
    ...contract,
    vehicle: booking.vehicle,
    priceBreakdown: booking.price,
    paymentMethod: booking.paymentMethod,
    demoStatus: 'Demo payment successful — not a real booking',
    draftId: booking.draft.draftId,
    createdAt: new Date().toISOString(),
    paymentStatus: 'PENDING',
    bookingStatus: 'PENDING',
    demo: true
  };
  localStorage.setItem(BOOKINGS_KEY, JSON.stringify([savedBooking, ...bookings]));
  return savedBooking;
}

export function getDemoBooking(bookingId) {
  const booking = getDemoBookings().find(item => (item.bookingId ?? item.id) === bookingId);
  if (!booking) return null;
  if (booking.bookingId) return booking;

  const vehicle = booking.vehicle
    ? normalizeVehicle(booking.vehicle)
    : getVehicles().find(item => String(item.vehicleId) === String(booking.draft?.vehicleId));
  if (!vehicle || !booking.draft) return null;
  return {
    ...toBookingContract({
      bookingId: booking.id,
      vehicleId: vehicle.vehicleId,
      pickupLocation: booking.draft.location,
      pickupDateTime: `${booking.draft.pickupDate}T${booking.draft.pickupTime}:00`,
      returnDateTime: `${booking.draft.returnDate}T${booking.draft.returnTime}:00`,
      rentalAmount: booking.price?.rentalSubtotal ?? booking.price?.total ?? 0,
      depositAmount: booking.price?.sampleDeposit ?? vehicle.depositAmount,
      createdAt: booking.createdAt
    }),
    vehicle,
    priceBreakdown: booking.price,
    paymentMethod: booking.paymentMethod,
    demoStatus: booking.status,
    draftId: booking.draft.draftId,
    demo: true
  };
}
