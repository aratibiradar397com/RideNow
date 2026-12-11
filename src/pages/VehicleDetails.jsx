
import { useEffect, useState } from 'react';
import { ArrowLeft, Bike, Check, ShieldCheck } from 'lucide-react';
import { getVehicles } from '../services/vehicleInventoryService.js';
import {
  formatVehicleDailyCap,
  getVehicleAvailabilityLabel,
  getVehicleDisplayType,
  getVehiclePrimaryImage
} from '../models/contracts.js';

function DetailRow({ label, value }) {
  return (
    <div className="vehicle-detail-row">
      <dt>{label}</dt>
      <dd>{value}</dd>
    </div>
  );
}

export default function VehicleDetails({
  vehicleId,
  location,
  onBack,
  onBookNow
}) {
  const [vehicle, setVehicle] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [bookingError, setBookingError] = useState('');

  useEffect(() => {
    const controller = new AbortController();

    async function loadVehicle() {
      try {
        setLoading(true);
        setError('');

        const vehicles = await getVehicles({
          signal: controller.signal
        });

        const selectedVehicle = vehicles.find(
          item => String(item.vehicleId) === String(vehicleId)
        );

        if (!selectedVehicle) {
          setVehicle(null);
          setError('We could not find this vehicle.');
          return;
        }

        setVehicle(selectedVehicle);
      } catch (err) {
        if (err.name !== 'AbortError') {
          setError(
            err.message || 'Unable to load vehicle details. Please try again.'
          );
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadVehicle();

    return () => controller.abort();
  }, [vehicleId]);

  if (loading) {
    return (
      <section className="not-found-page">
        <button
          className="page-back-arrow"
          type="button"
          onClick={onBack}
          aria-label="Go back"
        >
          <ArrowLeft size={18} />
        </button>
        <p>Loading vehicle details...</p>
      </section>
    );
  }

  if (error || !vehicle) {
    return (
      <section className="not-found-page">
        <button
          className="page-back-arrow"
          type="button"
          onClick={onBack}
          aria-label="Go back"
        >
          <ArrowLeft size={18} />
        </button>
        <p className="auth-eyebrow">RIDENOW VEHICLES</p>
        <h1>{error || 'We could not find this vehicle.'}</h1>
      </section>
    );
  }

  const selectedLocation = location || vehicle.locationBranch;
  const image = getVehiclePrimaryImage(vehicle);
  const availability = getVehicleAvailabilityLabel(
    vehicle.availabilityStatus
  );
  const dailyCap = formatVehicleDailyCap(vehicle);
  const isAvailable = vehicle.availabilityStatus === 'AVAILABLE';

  return (
    <section className="vehicle-detail-page">
      <div className="vehicle-detail-shell">
        <button
          className="page-back-arrow"
          type="button"
          onClick={onBack}
          aria-label="Go back"
        >
          <ArrowLeft size={18} />
        </button>

        <div className="vehicle-detail-grid">
          <div className="vehicle-detail-media">
            <img src={image.url} alt={image.altText} />
            <span className="sample-image-label">Vehicle image</span>
          </div>

          <div className="vehicle-detail-summary">
            <span className="vehicle-model-kicker">RIDENOW VEHICLE</span>
            <h1>{vehicle.vehicleName}</h1>
            <p className="vehicle-detail-type">
              {getVehicleDisplayType(vehicle)}
            </p>
            <p className="vehicle-detail-copy">
              {vehicle.description}
            </p>

            <div className="availability-panel">
              <div>
                <strong>Availability: {availability}</strong>
                <span>Pickup location: {vehicle.locationBranch}</span>
              </div>
            </div>

            <p className="sample-price">
              Daily rental cap <strong>{dailyCap}</strong>
            </p>

            <p className="detail-disclaimer">
              Final booking availability and pricing are checked by our
              booking service.
            </p>

            <button
              className="button button-primary vehicle-book-now"
              type="button"
              disabled={!isAvailable}
              onClick={() => {
                setBookingError('');

                try {
                  onBookNow(vehicle);
                } catch {
                  setBookingError(
                    'Unable to start booking. Please try again.'
                  );
                }
              }}
            >
              {isAvailable ? 'Book Now' : 'Currently Unavailable'}
            </button>

            {bookingError && (
              <p className="booking-error" role="alert">
                {bookingError}
              </p>
            )}
          </div>
        </div>

        <div className="vehicle-detail-panels">
          <section className="detail-panel">
            <h2><Bike size={19} /> Vehicle information</h2>
            <dl>
              <DetailRow label="Brand" value={vehicle.brand} />
              <DetailRow label="Model" value={vehicle.model} />
              <DetailRow label="Category" value={vehicle.category} />
              <DetailRow label="Fuel type" value={vehicle.fuelType} />

              {(vehicle.specifications || []).map(spec => (
                <DetailRow
                  key={spec.name}
                  label={spec.name}
                  value={spec.value}
                />
              ))}
            </dl>
          </section>

          <section className="detail-panel">
            <h2><ShieldCheck size={19} /> Rental information</h2>
            <dl>
              <DetailRow
                label="Requested location"
                value={selectedLocation}
              />
              <DetailRow
                label="Vehicle location"
                value={vehicle.locationBranch}
              />
              <DetailRow
                label="Availability"
                value={availability}
              />
              <DetailRow
                label="Hourly rate"
                value={`₹${Number(vehicle.pricePerHour).toLocaleString('en-IN')} / hour`}
              />
              <DetailRow
                label="Daily rental cap"
                value={dailyCap}
              />
              <DetailRow
                label="Refundable deposit"
                value={`₹${Number(vehicle.depositAmount).toLocaleString('en-IN')}`}
              />
            </dl>
          </section>
        </div>

        <div className="detail-reminder">
          <Check size={18} />
          <p>
            Vehicle information and pricing are retrieved from the
            RideNow backend. Availability is subject to confirmation
            during booking.
          </p>
        </div>
      </div>
    </section>
  );
}
