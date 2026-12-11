
import { useEffect, useMemo, useState } from 'react';
import { Heart, SlidersHorizontal } from 'lucide-react';
import { getVehicles } from '../../services/vehicleInventoryService.js';
import {
  formatVehicleDailyCap,
  getVehicleAvailabilityLabel,
  getVehicleDisplayType,
  getVehiclePrimaryImage
} from '../../models/contracts.js';
import SectionHeading from '../common/SectionHeading.jsx';

const filters = [
  'All',
  'Petrol Bikes',
  'Electric Bikes',
  'Petrol Scooters',
  'Electric Scooters'
];

export default function FeaturedVehicles() {
  const [filter, setFilter] = useState('All');
  const [saved, setSaved] = useState([]);
  const [vehicles, setVehicles] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const controller = new AbortController();

    async function loadVehicles() {
      try {
        setLoading(true);
        setError('');

        const result = await getVehicles({ signal: controller.signal });
        setVehicles(result);
      } catch (err) {
        if (err.name !== 'AbortError') {
          setError(err.message || 'Unable to load vehicles. Please try again.');
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadVehicles();

    return () => controller.abort();
  }, []);

  const visibleVehicles = useMemo(
    () => filter === 'All'
      ? vehicles
      : vehicles.filter(vehicle => {
          const category = `${
            vehicle.fuelType === 'ELECTRIC' ? 'Electric' : 'Petrol'
          } ${
            vehicle.category === 'SCOOTER' ? 'Scooters' : 'Bikes'
          }`;

          return category === filter;
        }),
    [filter, vehicles]
  );

  function toggleSaved(id) {
    setSaved(previous =>
      previous.includes(id)
        ? previous.filter(item => item !== id)
        : [...previous, id]
    );
  }

  return (
    <section className="content-section featured-section" id="featured">
      <SectionHeading
        title="Featured"
        accent="Models"
        subtitle="Browse available bikes and scooters from RideNow."
        action="View All Vehicles"
      />

      <div className="filter-row">
        <SlidersHorizontal size={16} />

        {filters.map(item => (
          <button
            key={item}
            className={filter === item ? 'filter-chip selected' : 'filter-chip'}
            onClick={() => setFilter(item)}
          >
            {item}
          </button>
        ))}
      </div>

      {loading && (
        <p className="empty-state">Loading available vehicles...</p>
      )}

      {error && (
        <div className="empty-state" role="alert">
          <p>{error}</p>
          <button
            className="button button-primary"
            onClick={() => window.location.reload()}
          >
            Try again
          </button>
        </div>
      )}

      {!loading && !error && (
        <>
          <div className="vehicle-grid">
            {visibleVehicles.map(vehicle => {
              const image = getVehiclePrimaryImage(vehicle);

              return (
                <article className="vehicle-card" key={vehicle.vehicleId}>
                  <span
                    className={
                      vehicle.fuelType === 'ELECTRIC'
                        ? 'vehicle-tag electric-tag'
                        : 'vehicle-tag'
                    }
                  >
                    {vehicle.fuelType === 'ELECTRIC' ? 'Electric' : 'Petrol'}
                  </span>

                  <button
                    className={
                      saved.includes(vehicle.vehicleId)
                        ? 'save-button saved'
                        : 'save-button'
                    }
                    aria-label={`Save ${vehicle.vehicleName}`}
                    onClick={() => toggleSaved(vehicle.vehicleId)}
                  >
                    <Heart
                      size={16}
                      fill={
                        saved.includes(vehicle.vehicleId)
                          ? 'currentColor'
                          : 'none'
                      }
                    />
                  </button>

                  <a
                    className="vehicle-card-main"
                    href={`#/vehicle/${vehicle.vehicleId}`}
                    aria-label={`View details for ${vehicle.vehicleName}`}
                  >
                    <img
                      src={image.url}
                      alt={image.altText}
                      loading="lazy"
                    />

                    <span className="vehicle-image-label">
                      RideNow vehicle
                    </span>

                    <div className="vehicle-info">
                      <h3>{vehicle.vehicleName}</h3>
                      <p>{getVehicleDisplayType(vehicle)}</p>

                      <div className="vehicle-highlights">
                        {(vehicle.specifications || [])
                          .slice(0, 2)
                          .map(spec => (
                            <span key={spec.name}>
                              {spec.name}: {spec.value}
                            </span>
                          ))}
                      </div>

                      <p className="vehicle-card-description">
                        {vehicle.description}
                      </p>
                    </div>
                  </a>

                  <div className="vehicle-bottom">
                    <span className="vehicle-availability">
                      {getVehicleAvailabilityLabel(vehicle.availabilityStatus)}
                      {' in '}
                      {vehicle.locationBranch}
                      <strong>{formatVehicleDailyCap(vehicle)}</strong>
                    </span>

                    <a
                      className="button button-primary book-button"
                      href={`#/vehicle/${vehicle.vehicleId}`}
                    >
                      View details
                    </a>
                  </div>
                </article>
              );
            })}
          </div>

          {visibleVehicles.length === 0 && (
            <p className="empty-state">
              No vehicles are available in this category.
            </p>
          )}
        </>
      )}
    </section>
  );
}
