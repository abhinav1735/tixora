# Tixora Frontend (HTML, CSS & Vanilla JavaScript)

Responsive customer booking website and admin dashboard for the Tixora Spring Boot backend.

## Technology
- HTML5
- CSS3 (responsive layouts; no CSS framework)
- Vanilla JavaScript (Fetch API; no frontend framework)
- Razorpay Standard Checkout (hosted checkout script)

## Folder layout
```
tixora-frontend/
├── index.html
├── admin.html
├── assets/
│   ├── css/styles.css
│   └── js/
│       ├── config.js
│       ├── api.js
│       ├── app.js
│       └── admin.js
└── README.md
```

## Run locally
1. Start the Spring Boot backend on `http://localhost:8080`.
2. Open `assets/js/config.js` and set `API_BASE_URL` to your backend URL if it differs.
3. Serve this folder using VS Code Live Server on port **5500** (or any port allowed by backend CORS).
4. Open `http://127.0.0.1:5500/index.html`.
5. Admin dashboard: `http://127.0.0.1:5500/admin.html`.

Do not open the HTML file directly with `file://`; use a local HTTP server.

## Customer flow
1. Register/sign in.
2. Browse movies and choose a show.
3. Select available seats (maximum 10 per booking, matching backend validation).
4. Create booking and review backend-calculated ticket subtotal, convenience fee, GST and total.
5. Pay through Razorpay Checkout. The frontend submits the Razorpay order/payment/signature to the backend verification endpoint.
6. View booking history/details and cancel eligible bookings. Cancellation fee/refund are calculated by the backend using the booking's saved policy snapshot.

## Admin features
- Dashboard statistics
- Movie CRUD
- Theatre CRUD
- Screen CRUD and seat generation
- Show create/update/deactivate
- Booking search, status filter, pagination and detail
- Payment/refund monitoring and status filter
- Customer search, profile and booking history
- Convenience fee, GST and cancellation pricing settings

## Backend endpoints used
Customer:
- `POST /api/auth/register`, `POST /api/auth/login`
- `GET /api/movies`, `GET /api/shows/movie/{movieId}`
- `GET /api/bookings/shows/{showId}/seats`, `POST /api/bookings`
- `POST /api/payments/create-order`, `POST /api/payments/verify`, `POST /api/payments/failure`
- `GET /api/bookings/my`, `GET /api/bookings/{bookingReference}`, `POST /api/bookings/{bookingReference}/cancel`

Admin:
- `GET /api/admin/dashboard/stats`
- CRUD `/api/movies`, `/api/theatres`, `/api/screens`
- `POST /api/seats/generate`
- `GET /api/shows/admin/all`, `POST/PUT/DELETE /api/shows`
- `GET /api/admin/bookings`, `GET /api/admin/bookings/{bookingReference}`
- `GET /api/admin/payments`, `/summary`, `/{paymentId}`
- `GET /api/admin/users`, `/{userId}`, `/{userId}/bookings`
- `GET/PUT /api/admin/pricing-settings`

## Important integration notes
- The frontend does not calculate final fees/taxes or cancellation refunds; the backend is the source of truth.
- Razorpay test/live credentials and signature verification stay on the backend. The frontend only uses the `razorpayKeyId` returned by `/api/payments/create-order`.
- Admin access is checked by the backend. The dashboard additionally checks the role returned by login for a friendlier experience; this is not a security boundary.
- Your backend CORS configuration must include the exact origin serving this frontend (for example `http://127.0.0.1:5500` or `http://localhost:5500`).
- Movie DTO currently exposes title, genre, language, duration and rating, but no poster image URL. Therefore the UI uses designed text posters instead of inventing image URLs.
- Current backend does not expose a customer profile endpoint, a city-list endpoint, or an admin refund action. Those are not fabricated in this frontend.
- Admin pricing request does not expose the `cancellationAllowedAfterShowStarts` field; the dashboard displays its current value read-only.
- Admin customer management API is read-only (search, view, booking history); the frontend does not invent enable/disable or edit endpoints.
- Show delete is the backend's soft-deactivation operation.
- Seat generation categories must match the backend `SeatCategory` enum. Adjust the category options in `assets/js/admin.js` if your enum names differ.
- `GET /api/shows/movie/{movieId}` and the customer seat availability endpoint are public in the supplied backend. All booking/payment actions require a valid customer JWT.

## Before deployment
- Use HTTPS and set `API_BASE_URL` to the deployed backend.
- Add the deployed frontend origin to backend CORS configuration.
- Configure Razorpay webhook and production secrets only on the backend.
- Test registration, login, a complete test payment, webhook confirmation, cancellation and refund reconciliation in Razorpay test mode.


## Authentication integration (matched to the supplied backend)
The backend `AuthController` accepts:
- Register: `{ "fullName": "...", "email": "...", "password": "..." }`
- Login: `{ "email": "...", "password": "..." }`

It returns `accessToken`, `tokenType`, `userId`, `fullName`, `email`, and `role` (`CUSTOMER` or `ADMIN`).
The revised frontend now:
- sends only the fields expected by each request (login does not send `fullName`);
- lowercases/trims email before sending;
- never attaches a previously stored bearer token to `/api/auth/login` or `/api/auth/register`;
- displays backend validation and authentication errors inside the form;
- disables the submit button while a request is in progress;
- stores the JWT and role only after a successful response;
- requires the `ADMIN` role before opening the admin workspace.

If the browser shows a CORS error, use one of the configured origins exactly, e.g. `http://127.0.0.1:5500` or `http://localhost:5500`. Do not mix the hostname between tabs; `localhost` and `127.0.0.1` are different browser origins and have separate localStorage sessions.


## Independent customer and admin sessions
The browser now stores sessions separately:
- Customer website: `tixora_customer_token`, `tixora_customer_user`
- Admin dashboard: `tixora_admin_token`, `tixora_admin_user`

Signing in or out of one area no longer changes the other area's session. Admin API requests explicitly use the admin token; customer API requests use the customer token. On first load, an old shared session is migrated only when its saved role matches the current area. Since the old implementation had only one shared token, it cannot recover a previously overwritten session; sign in once to each area after installing this update.
