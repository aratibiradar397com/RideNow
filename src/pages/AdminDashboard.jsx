import { useEffect, useMemo, useState } from 'react';
import {
  Activity, ArrowLeft, Bike, CalendarDays, CheckCircle2, Clock3, IndianRupee,
  LayoutDashboard, Search, Users, XCircle
} from 'lucide-react';
import { getDemoBookings } from '../services/mockBookingService.js';
import { getVehicles, saveVehicles } from '../services/vehicleInventoryService.js';
import {
  formatVehicleDailyCap,
  getVehicleAvailabilityLabel,
  getVehicleDisplayType,
  normalizeCustomer,
  normalizeVehicle,
  toBookingContract
} from '../models/contracts.js';
import '../styles/admin.css';

const TABS = [
  { id: 'overview', label: 'Overview', Icon: LayoutDashboard },
  { id: 'bookings', label: 'Bookings', Icon: CalendarDays },
  { id: 'vehicles', label: 'Vehicles', Icon: Bike },
  { id: 'customers', label: 'Customers', Icon: Users },
  { id: 'analytics', label: 'Analytics', Icon: Activity }
];

const SAMPLE_CUSTOMERS = [
  { customerId: 'DEMO-C-001', fullName: 'Demo Rider 01', email: 'rider01@example.test', phoneNumber: 'Not provided', accountStatus: 'ACTIVE', registrationDate: '2025-05-01' },
  { customerId: 'DEMO-C-002', fullName: 'Demo Rider 02', email: 'rider02@example.test', phoneNumber: 'Not provided', accountStatus: 'ACTIVE', registrationDate: '2025-06-01' },
  { customerId: 'DEMO-C-003', fullName: 'Demo Rider 03', email: 'rider03@example.test', phoneNumber: 'Not provided', accountStatus: 'ACTIVE', registrationDate: '2025-07-01' },
  { customerId: 'DEMO-C-004', fullName: 'Demo Rider 04', email: 'rider04@example.test', phoneNumber: 'Not provided', accountStatus: 'ACTIVE', registrationDate: '2025-08-01' },
  { customerId: 'DEMO-C-005', fullName: 'Demo Rider 05', email: 'rider05@example.test', phoneNumber: 'Not provided', accountStatus: 'ACTIVE', registrationDate: '2025-09-01' }
].map(normalizeCustomer);

const SAMPLE_BOOKING_TEMPLATES = [
  { bookingId: 'DEMO-RN-2401', customerId: 'DEMO-C-001', vehicleId: '1', startOffset: 4, days: 2, bookingStatus: 'PENDING', paymentStatus: 'PENDING' },
  { bookingId: 'DEMO-RN-2402', customerId: 'DEMO-C-002', vehicleId: '2', startOffset: 2, days: 1, bookingStatus: 'CONFIRMED', paymentStatus: 'PAID' },
  { bookingId: 'DEMO-RN-2403', customerId: 'DEMO-C-001', vehicleId: '3', startOffset: 10, days: 2, bookingStatus: 'CONFIRMED', paymentStatus: 'PAID' },
  { bookingId: 'DEMO-RN-2404', customerId: 'DEMO-C-003', vehicleId: '4', startOffset: -40, days: 1, bookingStatus: 'COMPLETED', paymentStatus: 'PAID' },
  { bookingId: 'DEMO-RN-2405', customerId: 'DEMO-C-004', vehicleId: '1', startOffset: -12, days: 3, bookingStatus: 'COMPLETED', paymentStatus: 'PAID' },
  { bookingId: 'DEMO-RN-2406', customerId: 'DEMO-C-005', vehicleId: '2', startOffset: 14, days: 1, bookingStatus: 'CANCELLED', paymentStatus: 'REFUNDED' }
];

const MONTHLY_BOOKING_TREND = [
  { month: 'May', bookings: 18, revenue: 24500 },
  { month: 'Jun', bookings: 26, revenue: 31800 },
  { month: 'Jul', bookings: 22, revenue: 28700 },
  { month: 'Aug', bookings: 34, revenue: 42600 },
  { month: 'Sep', bookings: 29, revenue: 37100 },
  { month: 'Oct', bookings: 41, revenue: 53400 }
];

const CATEGORIES = ['BIKE', 'SCOOTER'];
const FUEL_TYPES = ['PETROL', 'ELECTRIC'];
const AVAILABILITY_OPTIONS = ['AVAILABLE', 'RENTED', 'MAINTENANCE'];

function localDate(offsetDays) {
  const date = new Date();
  date.setDate(date.getDate() + offsetDays);
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

function addDays(date, days) {
  const value = new Date(`${date}T12:00:00`);
  value.setDate(value.getDate() + days);
  return `${value.getFullYear()}-${String(value.getMonth() + 1).padStart(2, '0')}-${String(value.getDate()).padStart(2, '0')}`;
}

function currency(amount) {
  return `₹${Number(amount || 0).toLocaleString('en-IN')}`;
}

function formatDateTime(value) {
  return value ? new Date(value).toLocaleString() : 'Not specified';
}

function formatRentalDuration(duration = {}) {
  const hours = duration.startedHours ?? 0;
  if (hours >= 24 && hours % 24 === 0) {
    const days = hours / 24;
    return `${days} day${days === 1 ? '' : 's'}`;
  }
  return `${hours} hour${hours === 1 ? '' : 's'}`;
}

function statusLabel(status = '') {
  return status.charAt(0) + status.slice(1).toLowerCase();
}

function categoryLabel(category) {
  return category === 'SCOOTER' ? 'Scooter' : 'Bike';
}

function createSampleBookings(inventory) {
  if (inventory.length === 0) return [];
  return SAMPLE_BOOKING_TEMPLATES.map(template => {
    const vehicle = inventory.find(item => item.vehicleId === template.vehicleId) || inventory[0];
    const pickupDate = localDate(template.startOffset);
    const returnDate = addDays(pickupDate, template.days);
    const pickupDateTime = new Date(`${pickupDate}T10:00:00`).toISOString();
    const returnDateTime = new Date(`${returnDate}T10:00:00`).toISOString();
    const customer = SAMPLE_CUSTOMERS.find(item => item.customerId === template.customerId);

    return {
      ...toBookingContract({
        bookingId: template.bookingId,
        customerId: template.customerId,
        vehicleId: vehicle.vehicleId,
        pickupLocation: vehicle.locationBranch,
        pickupDateTime,
        returnDateTime,
        rentalAmount: vehicle.dailyRentalCap * template.days,
        depositAmount: vehicle.depositAmount,
        paymentStatus: template.paymentStatus,
        bookingStatus: template.bookingStatus,
        createdAt: new Date(`${pickupDate}T09:00:00`).toISOString()
      }),
      customer,
      vehicle,
      source: 'Illustrative sample',
      demo: true
    };
  });
}

function combineBookings(inventory, savedBookings) {
  const sampleRecords = createSampleBookings(inventory);
  const localRecords = savedBookings.map(booking => {
    if (!booking.bookingId && booking.draft) {
      const savedVehicle = inventory.find(item => item.vehicleId === String(booking.vehicle?.vehicleId ?? booking.vehicle?.id ?? booking.draft.vehicleId))
        || (booking.vehicle && normalizeVehicle(booking.vehicle));
      if (!savedVehicle) return null;
      return {
        ...toBookingContract({
          bookingId: booking.id,
          customerId: null,
          vehicleId: savedVehicle.vehicleId,
          pickupLocation: booking.draft.location,
          pickupDateTime: `${booking.draft.pickupDate}T${booking.draft.pickupTime}:00`,
          returnDateTime: `${booking.draft.returnDate}T${booking.draft.returnTime}:00`,
          rentalAmount: booking.price?.rentalSubtotal ?? booking.price?.total ?? 0,
          depositAmount: booking.price?.sampleDeposit ?? savedVehicle.depositAmount,
          createdAt: booking.createdAt
        }),
        customer: null,
        vehicle: savedVehicle,
        paymentStatus: 'PENDING',
        bookingStatus: 'PENDING',
        source: 'Local demo history',
        demo: true
      };
    }

    const savedVehicle = inventory.find(item => item.vehicleId === String(booking.vehicleId))
      || (booking.vehicle && normalizeVehicle(booking.vehicle));
    const customer = SAMPLE_CUSTOMERS.find(item => item.customerId === booking.customerId) || null;

    return {
      ...booking,
      customer,
      vehicle: savedVehicle,
      source: 'Local demo history'
    };
  }).filter(Boolean);

  return [...localRecords, ...sampleRecords];
}

function emptyVehicleForm() {
  return {
    vehicleName: '',
    brand: '',
    model: '',
    category: 'BIKE',
    fuelType: 'PETROL',
    registrationNumber: '',
    pricePerHour: '',
    dailyRentalCap: '',
    depositAmount: '',
    location: 'Bengaluru',
    availability: 'AVAILABLE',
    description: '',
    image: ''
  };
}

function vehicleFormFrom(vehicle) {
  return {
    vehicleName: vehicle.vehicleName,
    brand: vehicle.brand,
    model: vehicle.model,
    category: vehicle.category,
    fuelType: vehicle.fuelType,
    registrationNumber: vehicle.registrationNumber,
    pricePerHour: String(vehicle.pricePerHour),
    dailyRentalCap: String(vehicle.dailyRentalCap),
    depositAmount: String(vehicle.depositAmount),
    location: vehicle.locationBranch,
    availability: vehicle.availabilityStatus,
    description: vehicle.description,
    image: vehicle.images[0]?.url || ''
  };
}

function statusClass(status) {
  return `admin-status admin-status-${status.toLowerCase()}`;
}

export default function AdminDashboard({ onBack }) {
  const [activeTab, setActiveTab] = useState('overview');
  const [inventory, setInventory] = useState([]);
  const [savedBookings, setSavedBookings] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [notice, setNotice] = useState('');
  const [bookingSearch, setBookingSearch] = useState('');
  const [bookingStatusFilter, setBookingStatusFilter] = useState('All statuses');
  const [selectedBooking, setSelectedBooking] = useState(null);
  const [vehicleSearch, setVehicleSearch] = useState('');
  const [vehicleEnergyFilter, setVehicleEnergyFilter] = useState('All');
  const [customerSearch, setCustomerSearch] = useState('');
  const [customerFilter, setCustomerFilter] = useState('All customers');
  const [selectedCustomer, setSelectedCustomer] = useState(null);
  const [vehicleForm, setVehicleForm] = useState(null);
  const [editingVehicleId, setEditingVehicleId] = useState(null);
  const [vehicleError, setVehicleError] = useState('');

  useEffect(() => {
    try {
      setInventory(getVehicles());
      setSavedBookings(getDemoBookings());
    } catch (error) {
      setLoadError(error instanceof Error ? error.message : 'The local demo dashboard data could not be loaded.');
    } finally {
      setIsLoading(false);
    }
  }, []);

  const bookingRecords = useMemo(
    () => combineBookings(inventory, savedBookings),
    [inventory, savedBookings]
  );
  const customers = useMemo(() => {
    const grouped = new Map();
    bookingRecords.forEach(booking => {
      if (!booking.customer) return;
      const key = booking.customer.customerId;
      if (!grouped.has(key)) {
        grouped.set(key, { ...booking.customer, bookings: [] });
      }
      grouped.get(key).bookings.push(booking);
    });
    return [...grouped.values()];
  }, [bookingRecords]);

  const bookingCounts = useMemo(() => ({
    total: bookingRecords.length,
    PENDING: bookingRecords.filter(item => item.bookingStatus === 'PENDING').length,
    CONFIRMED: bookingRecords.filter(item => item.bookingStatus === 'CONFIRMED').length,
    COMPLETED: bookingRecords.filter(item => item.bookingStatus === 'COMPLETED').length,
    CANCELLED: bookingRecords.filter(item => item.bookingStatus === 'CANCELLED').length
  }), [bookingRecords]);

  const revenueTotal = bookingRecords
    .filter(item => item.bookingStatus === 'COMPLETED')
    .reduce((sum, item) => sum + item.rentalAmount, 0);

  const filteredBookings = bookingRecords.filter(booking => {
    const searchText = `${booking.bookingId} ${booking.customer?.fullName || ''} ${booking.customer?.email || ''} ${booking.vehicle?.vehicleName || ''} ${booking.pickupLocation}`.toLowerCase();
    return searchText.includes(bookingSearch.toLowerCase())
      && (bookingStatusFilter === 'All statuses' || booking.bookingStatus === bookingStatusFilter.toUpperCase());
  });

  const filteredVehicles = inventory.filter(vehicle => {
    const searchText = `${vehicle.vehicleName} ${getVehicleDisplayType(vehicle)} ${vehicle.category} ${vehicle.locationBranch}`.toLowerCase();
    return searchText.includes(vehicleSearch.toLowerCase())
      && (vehicleEnergyFilter === 'All' || vehicle.fuelType === vehicleEnergyFilter.toUpperCase());
  });

  const filteredCustomers = customers.filter(customer => {
    const searchText = `${customer.fullName} ${customer.email} ${customer.phoneNumber}`.toLowerCase();
    const matchingSearch = searchText.includes(customerSearch.toLowerCase());
    const hasUpcoming = customer.bookings.some(booking => booking.bookingStatus === 'PENDING' || booking.bookingStatus === 'CONFIRMED');
    return matchingSearch
      && (customerFilter === 'All customers'
        || (customerFilter === 'Upcoming rentals' && hasUpcoming)
        || (customerFilter === 'Past rentals' && !hasUpcoming));
  });

  function persistInventory(nextInventory) {
    try {
      saveVehicles(nextInventory);
      setInventory(nextInventory);
      setVehicleError('');
      setNotice('Demo inventory saved in this browser.');
      return true;
    } catch (error) {
      setVehicleError(error instanceof Error ? error.message : 'The demo inventory could not be saved.');
      setNotice('');
      return false;
    }
  }

  function updateVehicleField(name, value) {
    setVehicleForm(previous => ({ ...previous, [name]: value }));
  }

  function saveVehicle(event) {
    event.preventDefault();
    const form = event.currentTarget;
    if (!form.reportValidity() || !vehicleForm) return;

    const hourlyRate = Number(vehicleForm.pricePerHour);
    const dailyCap = Number(vehicleForm.dailyRentalCap);
    const depositAmount = Number(vehicleForm.depositAmount);
    if (![hourlyRate, dailyCap, depositAmount].every(Number.isFinite) || hourlyRate <= 0 || dailyCap <= 0 || depositAmount < 0) {
      setVehicleError('Enter a valid hourly rate, daily cap, and non-negative deposit.');
      return;
    }

    const currentVehicle = inventory.find(item => item.vehicleId === String(editingVehicleId));
    const vehicleName = vehicleForm.vehicleName.trim();
    const updatedVehicle = {
      ...(currentVehicle || {}),
      vehicleId: currentVehicle?.vehicleId ?? `demo-${Date.now()}`,
      vehicleName,
      brand: vehicleForm.brand.trim(),
      model: vehicleForm.model.trim(),
      category: vehicleForm.category,
      fuelType: vehicleForm.fuelType,
      registrationNumber: vehicleForm.registrationNumber.trim(),
      pricePerHour: hourlyRate,
      dailyRentalCap: dailyCap,
      depositAmount,
      availabilityStatus: vehicleForm.availability,
      locationBranch: vehicleForm.location.trim(),
      description: vehicleForm.description.trim(),
      specifications: currentVehicle?.specifications || [],
      images: [{
        url: vehicleForm.image.trim() || currentVehicle?.images[0]?.url || 'https://images.unsplash.com/photo-1558981806-ec527fa84c39?auto=format&fit=crop&w=900&q=85',
        altText: `Sample image of ${vehicleName}`
      }]
    };
    const nextInventory = currentVehicle
      ? inventory.map(item => item.vehicleId === currentVehicle.vehicleId ? updatedVehicle : item)
      : [...inventory, updatedVehicle];

    if (persistInventory(nextInventory)) {
      setVehicleForm(null);
      setEditingVehicleId(null);
    }
  }

  function changeAvailability(vehicleId, availability) {
    persistInventory(inventory.map(vehicle => vehicle.vehicleId === String(vehicleId)
      ? {
        ...vehicle,
        availabilityStatus: availability
      }
      : vehicle));
  }

  function openVehicleForm(vehicle) {
    setEditingVehicleId(vehicle?.vehicleId ?? null);
    setVehicleForm(vehicle ? vehicleFormFrom(vehicle) : emptyVehicleForm());
    setVehicleError('');
    setNotice('');
  }

  const totalVehicles = inventory.length;
  const availableVehicles = inventory.filter(vehicle => vehicle.availabilityStatus === 'AVAILABLE').length;
  const rentedVehicles = inventory.filter(vehicle => vehicle.availabilityStatus === 'RENTED').length;

  if (isLoading) {
    return (
      <section className="admin-page">
        <div className="admin-shell"><p className="admin-notice" role="status">Loading demo dashboard data…</p></div>
      </section>
    );
  }

  if (loadError) {
    return (
      <section className="admin-page">
        <div className="admin-shell">
          <button className="page-back-arrow" type="button" onClick={onBack} aria-label="Go back"><ArrowLeft size={18} /></button>
          <div className="admin-error" role="alert">
            <h1>Dashboard data unavailable</h1>
            <p>{loadError}</p>
            <p>This frontend dashboard uses local browser storage and illustrative sample records only.</p>
          </div>
        </div>
      </section>
    );
  }

  return (
    <section className="admin-page">
      <div className="admin-shell">
        <div className="admin-heading">
          <div>
            <button className="page-back-arrow" type="button" onClick={onBack} aria-label="Go back"><ArrowLeft size={18} /></button>
            <p className="auth-eyebrow">RIDENOW OPERATIONS · FRONTEND DEMO</p>
            <h1>Admin Dashboard</h1>
            <p>Illustrative records and local demo inventory. No backend or live operations are connected.</p>
          </div>
          <span className="admin-demo-badge">DEMO DATA</span>
        </div>

        <nav className="admin-tabs" aria-label="Admin dashboard sections">
          {TABS.map(({ id, label, Icon }) => (
            <button
              type="button"
              key={id}
              className={activeTab === id ? 'admin-tab active' : 'admin-tab'}
              aria-current={activeTab === id ? 'page' : undefined}
              onClick={() => { setActiveTab(id); setNotice(''); }}
            >
              <Icon size={16} />{label}
            </button>
          ))}
        </nav>

        {notice && <p className="admin-notice" role="status">{notice}</p>}

        {activeTab === 'overview' && (
          <Overview
            bookingCounts={bookingCounts}
            customerCount={customers.length}
            totalVehicles={totalVehicles}
            availableVehicles={availableVehicles}
            rentedVehicles={rentedVehicles}
            revenueTotal={revenueTotal}
            bookings={bookingRecords}
            inventory={inventory}
          />
        )}

        {activeTab === 'bookings' && (
          <section className="admin-panel">
            <div className="admin-panel-heading">
              <div><h2>Booking Management</h2><p>Search local demo history and illustrative sample bookings.</p></div>
            </div>
            <div className="admin-toolbar">
              <label className="admin-search"><Search size={16} /><input value={bookingSearch} onChange={event => setBookingSearch(event.target.value)} placeholder="Search ID, rider, vehicle…" aria-label="Search bookings" /></label>
              <select value={bookingStatusFilter} onChange={event => setBookingStatusFilter(event.target.value)} aria-label="Filter bookings by status">
                {['All statuses', 'Pending', 'Confirmed', 'Completed', 'Cancelled'].map(status => <option key={status}>{status}</option>)}
              </select>
            </div>
            <div className="admin-table-wrap">
              <table className="admin-table">
                <thead><tr><th>Booking ID</th><th>Customer</th><th>Vehicle</th><th>Pickup → Drop-off</th><th>Duration</th><th>Amount</th><th>Payment</th><th>Status</th><th /></tr></thead>
                <tbody>
                  {filteredBookings.map(booking => (
                    <tr key={booking.bookingId}>
                      <td><strong>{booking.bookingId}</strong><small>{booking.source}</small></td>
                      <td>{booking.customer?.fullName || 'Demo customer'}<small>{booking.customer?.email || 'Details not retained'}</small></td>
                      <td>{booking.vehicle?.vehicleName || 'Vehicle unavailable'}<small>{booking.vehicle ? getVehicleDisplayType(booking.vehicle) : 'Demo vehicle'}</small></td>
                      <td>{booking.pickupLocation}<small>{formatDateTime(booking.pickupDateTime)} → {formatDateTime(booking.returnDateTime)}</small></td>
                      <td>{formatRentalDuration(booking.rentalDuration)}</td>
                      <td>{currency(booking.rentalAmount)}</td>
                      <td>{statusLabel(booking.paymentStatus)}</td>
                      <td><span className={statusClass(booking.bookingStatus)}>{statusLabel(booking.bookingStatus)}</span></td>
                      <td><button className="admin-text-button" type="button" onClick={() => setSelectedBooking(booking)}>Details</button></td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {filteredBookings.length === 0 && <p className="admin-empty">No demo bookings match these filters.</p>}
            </div>
            {selectedBooking && <BookingDetailsPanel booking={selectedBooking} onClose={() => setSelectedBooking(null)} />}
          </section>
        )}

        {activeTab === 'vehicles' && (
          <section className="admin-panel">
            <div className="admin-panel-heading">
              <div><h2>Vehicle Management</h2><p>Changes are stored in this browser and reflected in the demo fleet.</p></div>
              <button className="button button-primary" type="button" onClick={() => openVehicleForm(null)}>Add vehicle</button>
            </div>
            {vehicleForm && (
              <form className="admin-vehicle-form" onSubmit={saveVehicle}>
                <div className="admin-form-heading"><h3>{editingVehicleId ? 'Edit vehicle' : 'Add a vehicle'}</h3><button className="admin-icon-button" type="button" onClick={() => setVehicleForm(null)} aria-label="Close vehicle form"><XCircle size={18} /></button></div>
                <label>Vehicle name<input required value={vehicleForm.vehicleName} onChange={event => updateVehicleField('vehicleName', event.target.value)} /></label>
                <label>Brand<input required value={vehicleForm.brand} onChange={event => updateVehicleField('brand', event.target.value)} /></label>
                <label>Model<input required value={vehicleForm.model} onChange={event => updateVehicleField('model', event.target.value)} /></label>
                <label>Category<select value={vehicleForm.category} onChange={event => updateVehicleField('category', event.target.value)}>{CATEGORIES.map(category => <option key={category} value={category}>{categoryLabel(category)}</option>)}</select></label>
                <label>Fuel type<select value={vehicleForm.fuelType} onChange={event => updateVehicleField('fuelType', event.target.value)}>{FUEL_TYPES.map(fuelType => <option key={fuelType} value={fuelType}>{statusLabel(fuelType)}</option>)}</select></label>
                <label>Registration number<input required value={vehicleForm.registrationNumber} onChange={event => updateVehicleField('registrationNumber', event.target.value)} /></label>
                <label>Price per hour (₹)<input type="number" min="1" step="1" required value={vehicleForm.pricePerHour} onChange={event => updateVehicleField('pricePerHour', event.target.value)} /></label>
                <label>Daily rental cap (₹)<input type="number" min="1" step="1" required value={vehicleForm.dailyRentalCap} onChange={event => updateVehicleField('dailyRentalCap', event.target.value)} /></label>
                <label>Deposit amount (₹)<input type="number" min="0" step="1" required value={vehicleForm.depositAmount} onChange={event => updateVehicleField('depositAmount', event.target.value)} /></label>
                <label>Location<input required value={vehicleForm.location} onChange={event => updateVehicleField('location', event.target.value)} /></label>
                <label>Availability<select value={vehicleForm.availability} onChange={event => updateVehicleField('availability', event.target.value)}>{AVAILABILITY_OPTIONS.map(status => <option key={status} value={status}>{statusLabel(status)}</option>)}</select></label>
                <label className="admin-form-wide">Description<textarea required rows="2" value={vehicleForm.description} onChange={event => updateVehicleField('description', event.target.value)} /></label>
                <label className="admin-form-wide">Image URL<input type="url" value={vehicleForm.image} onChange={event => updateVehicleField('image', event.target.value)} placeholder="Optional" /></label>
                {vehicleError && <p className="booking-error admin-form-wide" role="alert">{vehicleError}</p>}
                <div className="admin-form-actions admin-form-wide"><button className="button button-outline" type="button" onClick={() => setVehicleForm(null)}>Cancel</button><button className="button button-primary" type="submit">Save vehicle</button></div>
              </form>
            )}
            {vehicleError && !vehicleForm && <p className="booking-error" role="alert">{vehicleError}</p>}
            <div className="admin-toolbar">
              <label className="admin-search"><Search size={16} /><input value={vehicleSearch} onChange={event => setVehicleSearch(event.target.value)} placeholder="Search vehicles…" aria-label="Search vehicles" /></label>
              <select value={vehicleEnergyFilter} onChange={event => setVehicleEnergyFilter(event.target.value)} aria-label="Filter vehicles by energy type">
                {['All', 'Petrol', 'Electric'].map(energy => <option key={energy}>{energy}</option>)}
              </select>
            </div>
            <div className="admin-table-wrap">
              <table className="admin-table">
                <thead><tr><th>Vehicle</th><th>Category</th><th>Location</th><th>Hourly / daily cap</th><th>Availability</th><th>Actions</th></tr></thead>
                <tbody>{filteredVehicles.map(vehicle => (
                  <tr key={vehicle.vehicleId}>
                    <td><strong>{vehicle.vehicleName}</strong><small>{vehicle.brand} {vehicle.model} · {vehicle.registrationNumber}</small></td>
                    <td>{categoryLabel(vehicle.category)}<small>{statusLabel(vehicle.fuelType)}</small></td>
                    <td>{vehicle.locationBranch}</td>
                    <td>₹{vehicle.pricePerHour}/hour<small>{formatVehicleDailyCap(vehicle)}</small></td>
                    <td><select className="admin-status-select" value={vehicle.availabilityStatus} onChange={event => changeAvailability(vehicle.vehicleId, event.target.value)} aria-label={`Set ${vehicle.vehicleName} availability`}>{AVAILABILITY_OPTIONS.map(status => <option key={status} value={status}>{statusLabel(status)}</option>)}</select></td>
                    <td><button className="admin-text-button" type="button" onClick={() => openVehicleForm(vehicle)}>Edit</button></td>
                  </tr>
                ))}</tbody>
              </table>
              {filteredVehicles.length === 0 && <p className="admin-empty">No vehicles match this filter.</p>}
            </div>
          </section>
        )}

        {activeTab === 'customers' && (
          <section className="admin-panel">
            <div className="admin-panel-heading"><div><h2>Customer Management</h2><p>Sample customer profiles and booking history. Contact data is not collected by this demo.</p></div></div>
            <div className="admin-toolbar">
              <label className="admin-search"><Search size={16} /><input value={customerSearch} onChange={event => setCustomerSearch(event.target.value)} placeholder="Search sample customers…" aria-label="Search customers" /></label>
              <select value={customerFilter} onChange={event => setCustomerFilter(event.target.value)} aria-label="Filter customers">
                {['All customers', 'Upcoming rentals', 'Past rentals'].map(filter => <option key={filter}>{filter}</option>)}
              </select>
            </div>
            <div className="admin-table-wrap">
              <table className="admin-table">
                <thead><tr><th>Customer</th><th>Email</th><th>Phone</th><th>Account status</th><th>Registered</th><th>Bookings</th><th>Booking history</th></tr></thead>
                <tbody>{filteredCustomers.map(customer => (
                  <tr key={customer.customerId}>
                    <td><strong>{customer.fullName}</strong></td><td>{customer.email}</td><td>{customer.phoneNumber}</td>
                    <td>{statusLabel(customer.accountStatus)}</td><td>{customer.registrationDate}</td><td>{customer.bookings.length}</td>
                    <td><button className="admin-text-button" type="button" onClick={() => setSelectedCustomer(customer)}>View history</button></td>
                  </tr>
                ))}</tbody>
              </table>
              {filteredCustomers.length === 0 && <p className="admin-empty">No sample customers match this filter.</p>}
            </div>
            {selectedCustomer && <CustomerHistoryPanel customer={selectedCustomer} onClose={() => setSelectedCustomer(null)} />}
          </section>
        )}

        {activeTab === 'analytics' && <Analytics bookings={bookingRecords} inventory={inventory} />}

        <p className="admin-footnote">Frontend prototype only. All displayed bookings, customer profiles, availability, and analytics are illustrative or local demo data—not live fleet or financial information.</p>
      </div>
    </section>
  );
}

function Overview({ bookingCounts, customerCount, totalVehicles, availableVehicles, rentedVehicles, revenueTotal, bookings, inventory }) {
  const stats = [
    { label: 'Total bookings', value: bookingCounts.total, Icon: CalendarDays },
    { label: 'Total customers', value: customerCount, Icon: Users },
    { label: 'Total vehicles', value: totalVehicles, Icon: Bike },
    { label: 'Available vehicles', value: availableVehicles, Icon: CheckCircle2 },
    { label: 'Rented vehicles', value: rentedVehicles, Icon: Clock3 },
    { label: 'Pending bookings', value: bookingCounts.PENDING, Icon: Clock3 },
    { label: 'Confirmed bookings', value: bookingCounts.CONFIRMED, Icon: CheckCircle2 },
    { label: 'Completed bookings', value: bookingCounts.COMPLETED, Icon: CheckCircle2 },
    { label: 'Cancelled bookings', value: bookingCounts.CANCELLED, Icon: XCircle },
    { label: 'Sample revenue', value: currency(revenueTotal), Icon: IndianRupee }
  ];

  return (
    <>
      <div className="admin-stats-grid">
        {stats.map(({ label, value, Icon }) => <article className="admin-stat-card" key={label}><span className="admin-stat-icon"><Icon size={17} /></span><span className="admin-stat-label">{label}</span><strong>{value}</strong></article>)}
      </div>
      <div className="admin-overview-grid">
        <section className="admin-panel">
          <div className="admin-panel-heading"><div><h2>Booking status</h2><p>Illustrative and local demo records</p></div></div>
          <div className="admin-status-list">
            {['PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED'].map(status => <div key={status}><span className={statusClass(status)}>{statusLabel(status)}</span><strong>{bookings.filter(item => item.bookingStatus === status).length}</strong></div>)}
          </div>
        </section>
        <section className="admin-panel">
          <div className="admin-panel-heading"><div><h2>Fleet availability</h2><p>Local demo inventory status</p></div></div>
          <div className="admin-fleet-list">{inventory.slice(0, 5).map(vehicle => <div key={vehicle.vehicleId}><span>{vehicle.vehicleName}</span><span className={statusClass(vehicle.availabilityStatus)}>{getVehicleAvailabilityLabel(vehicle.availabilityStatus)}</span></div>)}</div>
        </section>
      </div>
      <section className="admin-panel admin-revenue-overview">
        <div className="admin-panel-heading"><div><h2>Revenue overview</h2><p>Completed demo bookings only · not actual revenue</p></div><strong>{currency(revenueTotal)}</strong></div>
        <RevenueChart />
      </section>
    </>
  );
}

function BookingDetailsPanel({ booking, onClose }) {
  return (
    <section className="admin-detail-panel" aria-label={`Details for ${booking.bookingId}`}>
      <div className="admin-panel-heading"><div><h3>Booking details · {booking.bookingId}</h3><p>{booking.source}</p></div><button className="admin-icon-button" type="button" onClick={onClose} aria-label="Close booking details"><XCircle size={19} /></button></div>
      <div className="admin-detail-grid">
        <p><span>Customer ID</span><strong>{booking.customerId || 'Not linked'}</strong><small>{booking.customer?.fullName || 'Demo details not retained'}</small></p>
        <p><span>Vehicle ID</span><strong>{booking.vehicleId}</strong><small>{booking.vehicle?.vehicleName || 'Vehicle unavailable'}</small></p>
        <p><span>Pickup</span><strong>{formatDateTime(booking.pickupDateTime)}</strong><small>{booking.pickupLocation}</small></p>
        <p><span>Return</span><strong>{formatDateTime(booking.returnDateTime)}</strong><small>{formatRentalDuration(booking.rentalDuration)}</small></p>
        <p><span>Rental amount</span><strong>{currency(booking.rentalAmount)}</strong><small>Illustrative estimate only</small></p>
        <p><span>Deposit</span><strong>{currency(booking.depositAmount)}</strong><small>Refundable sample amount</small></p>
        <p><span>Payment status</span><strong>{statusLabel(booking.paymentStatus)}</strong></p>
        <p><span>Booking status</span><strong>{statusLabel(booking.bookingStatus)}</strong></p>
        <p><span>Created</span><strong>{formatDateTime(booking.createdAt)}</strong></p>
      </div>
    </section>
  );
}

function CustomerHistoryPanel({ customer, onClose }) {
  return (
    <section className="admin-detail-panel" aria-label={`${customer.fullName} booking history`}>
      <div className="admin-panel-heading"><div><h3>{customer.fullName} · booking history</h3><p>{customer.email}</p></div><button className="admin-icon-button" type="button" onClick={onClose} aria-label="Close customer history"><XCircle size={19} /></button></div>
      <div className="admin-customer-history">{customer.bookings.map(booking => <div key={booking.bookingId}><strong>{booking.bookingId} · {booking.vehicle?.vehicleName || 'Vehicle unavailable'}</strong><span>{formatDateTime(booking.pickupDateTime)} to {formatDateTime(booking.returnDateTime)} · {statusLabel(booking.bookingStatus)} · {currency(booking.rentalAmount)}</span></div>)}</div>
    </section>
  );
}

function RevenueChart() {
  const maxRevenue = Math.max(...MONTHLY_BOOKING_TREND.map(item => item.revenue));
  return (
    <div className="admin-chart" role="img" aria-label="Illustrative monthly revenue chart from May to October">
      {MONTHLY_BOOKING_TREND.map(item => <div className="admin-chart-column" key={item.month}><strong>{currency(item.revenue)}</strong><div><span style={{ height: `${Math.max(8, item.revenue / maxRevenue * 100)}%` }} /></div><small>{item.month}</small></div>)}
    </div>
  );
}

function Analytics({ bookings, inventory }) {
  const energyCounts = inventory.reduce((counts, vehicle) => {
    const energy = vehicle.fuelType === 'ELECTRIC' ? 'Electric' : 'Petrol';
    counts[energy] += bookings.filter(booking => booking.vehicleId === vehicle.vehicleId).length;
    return counts;
  }, { Petrol: 0, Electric: 0 });
  const maxEnergyCount = Math.max(1, energyCounts.Petrol, energyCounts.Electric);
  const popularity = inventory.map(vehicle => ({
    vehicle,
    count: bookings.filter(booking => booking.vehicleId === vehicle.vehicleId).length
  })).sort((a, b) => b.count - a.count);
  const maxPopularity = Math.max(1, ...popularity.map(item => item.count));
  const maxTrend = Math.max(...MONTHLY_BOOKING_TREND.map(item => item.bookings));

  return (
    <div className="admin-analytics">
      <section className="admin-panel">
        <div className="admin-panel-heading"><div><h2>Booking trends</h2><p>Illustrative monthly booking counts</p></div></div>
        <div className="admin-trend-chart" role="img" aria-label="Illustrative booking counts from May to October">
          {MONTHLY_BOOKING_TREND.map(item => <div className="admin-trend-row" key={item.month}><span>{item.month}</span><div><i style={{ width: `${item.bookings / maxTrend * 100}%` }} /></div><strong>{item.bookings}</strong></div>)}
        </div>
      </section>
      <section className="admin-panel">
        <div className="admin-panel-heading"><div><h2>Petrol vs electric</h2><p>Bookings by sample vehicle type</p></div></div>
        <div className="admin-energy-chart">{['Petrol', 'Electric'].map(energy => <div className="admin-energy-row" key={energy}><div><span>{energy}</span><strong>{energyCounts[energy]}</strong></div><div className="admin-energy-track"><i className={energy === 'Electric' ? 'electric' : ''} style={{ width: `${energyCounts[energy] / maxEnergyCount * 100}%` }} /></div></div>)}</div>
      </section>
      <section className="admin-panel">
        <div className="admin-panel-heading"><div><h2>Vehicle popularity</h2><p>Illustrative booking count by vehicle</p></div></div>
        <div className="admin-popularity-list">{popularity.map(({ vehicle, count }) => <div key={vehicle.vehicleId}><span>{vehicle.vehicleName}</span><div><i style={{ width: `${count / maxPopularity * 100}%` }} /></div><strong>{count}</strong></div>)}</div>
      </section>
      <section className="admin-panel">
        <div className="admin-panel-heading"><div><h2>Revenue trends</h2><p>Illustrative frontend values only · not actual revenue</p></div></div>
        <RevenueChart />
      </section>
      <p className="admin-footnote">Charts use hard-coded illustrative frontend data and are not calculated from live transactions.</p>
    </div>
  );
}
