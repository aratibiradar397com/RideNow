
import { getVehicleDisplayType, getVehiclePrimaryImage } from '../../models/contracts.js';

function formatRentalDate(date, time) {
  if (!date || !time) return 'Not selected';

  return new Date(`${date}T${time}:00`).toLocaleString('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short'
  });
}

function formatCurrency(value) {
  return `₹${Number(value || 0).toLocaleString('en-IN')}`;
}

export default function BookingSummary({
  vehicle,
  draft,
  showPrice = false,
  quote = null
}) {
  const image = getVehiclePrimaryImage(vehicle);

  return (
    <aside className="booking-summary">
      <div className="booking-vehicle">
        <img src={image.url} alt={image.altText} />
        <div>
          <span className="vehicle-model-kicker">RIDENOW VEHICLE</span>
          <h2>{vehicle.vehicleName}</h2>
          <p>{getVehicleDisplayType(vehicle)}</p>
        </div>
      </div>

      <dl className="booking-summary-details">
        <div>
          <dt>Pickup location</dt>
          <dd>{draft.location}</dd>
        </div>

        <div>
          <dt>Pickup</dt>
          <dd>{formatRentalDate(draft.pickupDate, draft.pickupTime)}</dd>
        </div>

        <div>
          <dt>Return</dt>
          <dd>{formatRentalDate(draft.returnDate, draft.returnTime)}</dd>
        </div>

        {draft.customer?.name && (
          <div>
            <dt>Rider</dt>
            <dd>{draft.customer.name}</dd>
          </div>
        )}
      </dl>

      {showPrice && (
        <div className="booking-price-list">
          <h3>Rental price breakdown</h3>

          {quote ? (
            <>
              <div>
                <span>Rental duration</span>
                <strong>{quote.startedHours} hours</strong>
              </div>

              <div>
                <span>Hourly rental amount</span>
                <strong>{formatCurrency(quote.hourlyAmount)}</strong>
              </div>

              <div>
                <span>Daily rental cap</span>
                <strong>{formatCurrency(quote.dailyCapAmount)}</strong>
              </div>

              <div>
                <span>Rental amount</span>
                <strong>{formatCurrency(quote.rentalAmount)}</strong>
              </div>

              <div>
                <span>Refundable deposit</span>
                <strong>{formatCurrency(quote.depositAmount)}</strong>
              </div>

              <div className="booking-price-total">
                <span>Rental + deposit</span>
                <strong>
                  {formatCurrency(
                    Number(quote.rentalAmount) +
                    Number(quote.depositAmount)
                  )}
                </strong>
              </div>

              <p>
                Rental charges and deposit are calculated by the
                RideNow booking service. Deposit authorization is
                handled separately.
              </p>
            </>
          ) : (
            <p>Live rental quote has not been loaded yet.</p>
          )}
        </div>
      )}
    </aside>
  );
}
