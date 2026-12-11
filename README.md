# RideNow Frontend

## Requirements
- Node.js (LTS recommended)
- npm

## Run
1. Extract/open this folder in VS Code.
2. Open a terminal in this folder.
3. Run `npm install`
4. Run `npm run dev`
5. Open the localhost URL shown by Vite.

## Production build
Run `npm run build`.

## Notes
- This is a frontend prototype. It does not provide live fleet inventory, online booking, accounts, or payments.
- Vehicle cards and details use sample images, vehicle information, prices, locations, and availability statuses for demonstration only. They are dummy values and do not describe RideNow's real fleet or live inventory.
- Availability is not checked online. Search validates the form but does not fetch live availability or create a booking.
- Search validates the form but does not yet fetch live availability.
- Vehicle cards open detail pages containing additional sample vehicle and rental information.
- The home page hero starts with a "Select Location" prompt and the default scenic image. Choosing Vijayapura, Bengaluru, Mysuru, or Hubballi displays that city's attraction photos in an automatic 2.5-second loop. The slider has no manual controls; automatic motion is paused for visitors who prefer reduced motion. Clicking the RideNow logo resets the page to the default image and "Select Location" prompt.
- The About Us section presents RideNow's prototype status and product roadmap without implying that live rental operations are available.
- Hero photos are curated Wikimedia Commons images. Their creator, license, and source metadata are retained in `src/data/locations.js`; no photo-credit line is shown over the hero. These highlights are trip inspiration, not live directions or travel-time estimates.
- Sign-in and sign-up forms demonstrate required fields and browser validation only. They do not create accounts, send, or store credentials.
- Vehicle details include a Book Now demo flow through sign-in/sign-up, rider and rental details, an itemized estimate, simulated payment outcomes, confirmation, and My Bookings. The booking draft is kept in the current browser tab; sample booking history is stored locally in the browser and can be cleared from My Bookings. Credentials and payment details are not stored.
- Booking prices, fees, estimated taxes, deposits, payment results, and booking references in this flow are mock data only. No account, availability check, vehicle reservation, payment, notification, or real booking is created. The mock behavior remains isolated in `src/services/mockBookingService.js`; future network access belongs in `src/services/api/`.
- Support links open focused contact, FAQ, or policy pages; each link displays only its selected topic. Use the page-level back arrow, browser Back, or a deliberate rightward swipe starting just inside the left screen edge on an inner page to return to the previous page. The contact form validates and displays a notice; it does not transmit or store messages. The support email link opens the user's email application.
- Rental, cancellation, privacy, and terms content is prototype guidance, not a finalized contract. Unconfigured fees, deposits, eligibility rules, and legal/business details are explicitly identified as pending.
- Newsletter submission remains a placeholder until connected to a backend.
- The Admin Dashboard demo is available at `#/admin` and from the footer. Its booking/customer records and analytics are illustrative, while vehicle edits are stored in the current browser and reflected in the demo fleet. It has no administrator authentication, backend, or live operational data and must not be used to manage real rentals.
- External landmark, vehicle, and manufacturer images and Google Fonts require internet access.

## Java Spring Boot / MySQL integration foundation

The frontend remains in demo mode. No backend URL is contacted unless API functions in `src/services/api/` are explicitly used. Create a local `.env` from `.env.example` and set `VITE_API_BASE_URL` to the Spring Boot API root (for example `http://localhost:8080/api/v1`). Do not put credentials or secrets in Vite environment variables; Vite exposes `VITE_*` values to the browser.

### Shared JSON models

The browser/admin inventory, mock booking records, and future API are aligned to these camelCase JSON fields. IDs are strings, dates are ISO-8601, statuses are uppercase enums, and all monetary numbers are INR values represented as decimal-compatible JSON numbers (use `BigDecimal` and suitable `DECIMAL` columns in Java/MySQL).

- **Vehicle:** `vehicleId`, `vehicleName`, `brand`, `model`, `category` (`BIKE` or `SCOOTER`), `fuelType` (`PETROL` or `ELECTRIC`), `registrationNumber`, `description`, `specifications` (array of `{ name, value }`), `pricePerHour`, `dailyRentalCap`, `depositAmount`, `locationBranch`, `availabilityStatus` (`AVAILABLE`, `RENTED`, `MAINTENANCE`), `images` (array of `{ url, altText }`).
- **Customer:** `customerId`, `fullName`, `email`, `phoneNumber`, `accountStatus` (`ACTIVE`, `INACTIVE`, `SUSPENDED`), `registrationDate` (`YYYY-MM-DD`). Passwords are never part of a customer response model.
- **Booking:** `bookingId`, `customerId` (nullable only for a guest/demo flow), `vehicleId`, `pickupLocation`, `pickupDateTime`, `returnDateTime` (ISO-8601 timestamps), `rentalDuration` (`hours`, `startedHours`), `rentalAmount`, `depositAmount`, `paymentStatus` (`PENDING`, `PAID`, `FAILED`, `REFUNDED`), `bookingStatus` (`PENDING`, `CONFIRMED`, `COMPLETED`, `CANCELLED`), `createdAt`.

The `contracts.js` module contains shared status values, model normalization, display formatting, and the rental policy constants. Preserve the existing demo estimate behavior until a backend pricing quote is connected; the API must authoritatively apply hourly billing for every started hour, the daily rental cap, same-branch returns, the 15-minute return grace period, free cancellation until 12 hours before pickup, and separate refundable deposits. These policies are not a claim that the current mock flow enforces or executes those rental operations.

### Prepared service endpoints

The service methods under `src/services/api/` expect JSON responses and return the parsed response body. Collection endpoints should return arrays; single-resource endpoints should return the model above. Errors are raised as `ApiError` with HTTP status/code/details instead of being converted into successful empty results. `useApiResource` provides abortable loading/success/empty/error state handling for future API-backed screens. Existing demo pages continue to use local mock services.

| Service | Method and endpoint | Request / response |
|---|---|---|
| Auth | `POST /auth/register`, `/auth/login`, `/auth/logout`, `/auth/refresh` | Register/login JSON; return account/session metadata. Prefer secure HttpOnly cookies for browser sessions. |
| Vehicles | `GET /vehicles`, `GET /vehicles/{vehicleId}` | Optional list filters: `location`, `category`, `fuelType`, `availabilityStatus`; return Vehicle or Vehicle array. |
| Vehicles | `POST /vehicles`, `PUT /vehicles/{vehicleId}`, `PATCH /vehicles/{vehicleId}/availability` | Vehicle JSON; availability patch body: `{ "availabilityStatus": "AVAILABLE" }`. Admin authorization belongs on the backend. |
| Customers | `GET /customers`, `GET /customers/{customerId}`, `POST /customers`, `PUT /customers/{customerId}`, `GET /customers/{customerId}/bookings` | Customer JSON and related Booking arrays; never return passwords. |
| Bookings | `GET /bookings`, `GET /bookings/{bookingId}`, `POST /bookings` | List filters: `bookingStatus`, `customerId`; create with customer/vehicle IDs, pickup location, and ISO pickup/return timestamps. Return the authoritative Booking and price breakdown. Supports `Idempotency-Key` on create. |
| Bookings | `PATCH /bookings/{bookingId}/status`, `POST /bookings/{bookingId}/cancellation` | Status body: `{ "bookingStatus": "CONFIRMED" }`; enforce cancellation eligibility and same-branch rules on the server. |
| Payments | `POST /payments/intents`, `GET /payments/{paymentId}`, `POST /payments/{paymentId}/refunds` | Payment intent body: `{ "bookingId": "...", "paymentMethod": "..." }`; return provider-safe status/reference, never card credentials. |
| Admin | `GET /admin/dashboard/overview`, `GET /admin/analytics` | Return aggregates and time-bucketed reports calculated from persisted server records, not hard-coded frontend examples. |

These are frontend contract targets, not a claim that matching Spring Boot controllers, MySQL tables, authentication, payment processing, or live analytics exist.

### Backend endpoints currently implemented

The separate `backend/` Spring Boot service currently implements:

| Method | Endpoint | Access | Notes |
|---|---|---|---|
| `POST` | `/api/v1/auth/register`, `/api/v1/auth/login`, `/api/v1/auth/logout` | Public (logout requires token) | BCrypt passwords and revocable JWT access tokens. |
| `GET`, `PATCH` | `/api/v1/customers/me` | Authenticated customer | Read and update the signed-in customer profile. |
| `GET` | `/api/v1/vehicles`, `/api/v1/vehicles/{vehicleId}`, `/api/v1/branches` | Public | Vehicle search/detail and branch listing. |
| `POST`, `PUT`, `PATCH`, `DELETE` | `/api/v1/vehicles...` | Admin | Create, update, set availability, and deactivate vehicles. |
| `GET` | `/api/v1/vehicles/availability`, `/api/v1/bookings/quote` | Public | Availability check and server-calculated rental estimate. |
| `POST`, `GET` | `/api/v1/bookings` | Customer create; admin list | Create uses `Idempotency-Key`; admin list optionally filters by `bookingStatus`. |
| `GET` | `/api/v1/customers/me/bookings`, `/api/v1/bookings/{bookingId}` | Customer (admin may view booking details) | Customer booking history and authorized booking detail. |
| `POST`, `PATCH` | `/api/v1/bookings/{bookingId}/cancellation`, `/api/v1/bookings/{bookingId}/status` | Customer/admin cancellation; admin status update | Cancellation and status transitions remain subject to server business rules. |
| `POST` | `/api/v1/bookings/{bookingId}/payments/order`, `/api/v1/bookings/{bookingId}/payments/verify` | Booking owner | Razorpay rental order creation and signed callback verification, followed by server-side payment lookup/capture. Configure backend-only `RAZORPAY_KEY_ID` and `RAZORPAY_KEY_SECRET`; missing credentials produce an explicit service-unavailable response. |
| `GET` | `/api/v1/admin/dashboard`, `/api/v1/admin/customers?search=...` | Admin | Counts and customer search use persisted records. Revenue is intentionally not reported until trusted payment records are implemented. |

These backend routes are not yet wired into the React screens; the customer and admin UI remains in demo mode. The payment endpoints cover rental payment only. Separate deposit authorization, refund execution, webhooks, and the final booking confirmation step are not implemented; a rental payment therefore leaves the booking in `PENDING_PAYMENT` and is not presented as a completed booking. Do not use this partial payment flow for live rentals.

The cancellation policy selected for the next implementation step is: 12 or more hours before pickup, 0% fee and 100% rental refund; 6 to under 12 hours, 25% fee and 75% refund; under 6 hours before pickup, 50% fee and 50% refund; no-show, 100% fee and no refund. These rates are documented decisions but are not yet enforced. Paid cancellations remain blocked until provider refunds are implemented. Run backend tests with `mvn -f backend\\pom.xml test`.
