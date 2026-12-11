
import { useEffect, useState } from 'react';
import BookingPageFrame from '../components/booking/BookingPageFrame.jsx';
import BookingSummary from '../components/booking/BookingSummary.jsx';
import { getVehicles } from '../services/vehicleInventoryService.js';
import { getBookingDraft } from '../services/mockBookingService.js';

export default function BookingReview({ onBack }) {
  const [draft] = useState(() => getBookingDraft());
  const [vehicle, setVehicle] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const controller = new AbortController();

    async function loadVehicle() {
      if (!draft?.vehicleId) {
        setLoading(false);
        return;
      }

      try {
        setLoading(true);
        setError('');

        const vehicles = await getVehicles({
          signal: controller.signal
        });

        const selectedVehicle = vehicles.find(
          item => String(item.vehicleId) === String(draft.vehicleId)
        );

        if (!selectedVehicle) {
          setError('The selected vehicle is no longer in our inventory.');
          return;
        }

        setVehicle(selectedVehicle);
      } catch (err) {
        if (err.name !== 'AbortError') {
          setError(err.message || 'Unable to load vehicle information.');
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadVehicle();

    return () => controller.abort();
  }, [draft?.vehicleId]);

  if (loading) {
    return (
      <BookingPageFrame title="Loading booking review" onBack={onBack}>
        <p className="booking-notice">
          Loading your vehicle and booking information...
        </p>
      </BookingPageFrame>
    );
  }

  if (!draft || !vehicle || error) {
    return (
      <BookingPageFrame title="Review unavailable" onBack={onBack}>
        <p className="booking-notice">
          {error || 'Your booking draft is missing. Start again from a vehicle.'}
        </p>
        <a className="button button-primary" href="#featured">
          Explore vehicles
        </a>
      </BookingPageFrame>
    );
  }

  return (
    <BookingPageFrame title="Review your booking" onBack={onBack}>
      <p className="booking-intro">
        Check your selected vehicle, rental details, and estimated costs
        before continuing.
      </p>

      <div className="booking-columns booking-review-columns">
        <BookingSummary
          vehicle={vehicle}
          draft={draft}
          showPrice
        />

        <section className="booking-next-panel">
          <h2>Before you continue</h2>
          <p>
            Your vehicle information is retrieved from RideNow's backend.
            Final availability and booking charges must be verified
            before a booking is created.
          </p>

          <a className="button button-outline" href="#/booking/details">
            Edit details
          </a>

          <a className="button button-primary" href="#/booking/payment">
            Continue to payment
          </a>
        </section>
      </div>
    </BookingPageFrame>
  );
}
