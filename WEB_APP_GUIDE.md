# DukaanX — Web App Build Guide

This guide is for building a **frontend web app** on top of the DukaanX backend, and for **running the backend locally** so you can develop and test against it. It does not repeat every request/response schema — for that, see [API_DOCS.md](API_DOCS.md), which documents all endpoints in full. This file focuses on: getting the server running, how auth works from a frontend's point of view, and what screens to build.

---

## 1. Run the backend locally

### Prerequisites
- Docker + Docker Compose
- (Only if you want to run the Java app outside Docker) Java 21 + Maven

### Steps

1. Copy the env file and fill in whatever you have (SMTP/Razorpay/SMS/WhatsApp keys can stay as placeholders for local dev — those features will just log a warning and skip instead of failing):
   ```bash
   cp .env.example .env
   ```
   At minimum, set a real `JWT_SECRET` (any random 32+ character string).

2. Start everything (Postgres + Redis + the app) with Docker Compose:
   ```bash
   docker-compose up -d
   ```
   Flyway runs all DB migrations automatically on startup — you don't need to create tables by hand.

3. Confirm it's up:
   ```bash
   curl http://localhost:8080/api/actuator/health
   ```
   Should return `{"status":"UP"}`.

4. **Swagger UI** (interactive API explorer — useful while building the frontend):
   ```
   http://localhost:8080/api/swagger-ui.html
   ```

### Running just the app locally against Docker's DB (faster iteration)
If you're actively changing backend code and don't want to rebuild the Docker image every time:
```bash
docker-compose up -d postgres redis
DB_HOST=localhost DB_PORT=5432 DB_NAME=dukaanx DB_USERNAME=dukaanx DB_PASSWORD=dukaanx123 \
REDIS_HOST=localhost REDIS_PORT=6379 REDIS_PASSWORD=redis123 \
JWT_SECRET=any-32-char-plus-random-string SPRING_PROFILES_ACTIVE=dev \
./mvnw spring-boot:run
```
The API is then live at `http://localhost:8080/api`.

### CORS
CORS is already open (`allowedOriginPatterns: "*"`) on the backend, so your frontend dev server (Vite on `:5173`, CRA on `:3000`, whatever) can call `http://localhost:8080/api` directly with no proxy needed.

---

## 2. Auth flow (what the frontend needs to implement)

All API paths are prefixed with `/api` (server) + `/v1` (versioning), e.g. `http://localhost:8080/api/v1/auth/login`.

1. **Register** — `POST /v1/auth/register` → returns `accessToken` + `refreshToken` immediately (no OTP needed for the very first signup). Store both (e.g. `accessToken` in memory/localStorage, `refreshToken` in localStorage).
2. **Login** — `POST /v1/auth/login`. Two possible outcomes:
   - Known device → same as register, tokens returned directly.
   - **New/unrecognized device** → `requiresDeviceVerification: true` + a `deviceVerificationToken`, no access token yet. Backend sends an OTP by SMS. Frontend must show an OTP entry screen, then call `POST /v1/auth/device/verify-otp` with that token + the OTP to get the real tokens.
3. **Every protected request** → header `Authorization: Bearer <accessToken>`.
4. **Access token expires in 24h** (`expiresIn` in the response, seconds). When it does (API returns `401`), call `POST /v1/auth/refresh-token` with the `refreshToken` to get a new pair. If that also fails, force logout → back to login screen.
5. **Logout** — `POST /v1/auth/logout`, then clear local tokens.

Two roles exist: `SHOP_OWNER` (the actual app) and `ADMIN` (a separate back-office). Build them as two separate frontends/route-groups — an admin shouldn't see the shop-owner UI and vice versa.

---

## 3. Screen map — what to build, mapped to APIs

This is the recommended page structure for the shop-owner web app. Each bullet is a screen; the endpoints listed are what it needs. Full request/response shapes are in the linked section of API_DOCS.md.

### Auth
- **Login** / **Register** / **OTP verification** → [Section 1](API_DOCS.md#1-authentication)
- **Forgot / Reset password**

### Dashboard (landing page after login)
- Today's sales, purchases, expenses, profit, outstanding, low-stock alerts, recent bills → `GET /v1/dashboard` (single call, everything needed for the home screen)

### Billing (the core screen — this is what a shop owner uses all day)
- **New Bill / POS screen**: product search/barcode scan → add line items → toggle GST/non-GST → pick payment mode → `POST /v1/billing/invoices`
  - If GST invoice: need a "Place of Supply" field (state dropdown) — this decides CGST+SGST vs IGST automatically on the backend.
- **Invoice list** (search/filter by date, customer, status) → `GET /v1/billing/invoices`
- **Invoice detail** → view, "Download PDF" button (`GET /v1/billing/invoices/{id}/pdf`), "Send via WhatsApp" button, "Record Payment" (for partially-paid), "Cancel" / "Delete"
- **Estimates/Quotations**: same form as billing but no payment step; a "Convert to Invoice" button on the detail page → [Section 7](API_DOCS.md#7-billing)

### Inventory
- **Product list** (search, filter by category/brand, low-stock filter) + **Add/Edit product** (with image upload, HSN code, GST%, opening stock)
- **Categories** / **Brands** management (simple CRUD lists)
- **Stock adjustment** modal on a product (ADD/REMOVE/DAMAGE/RETURN/OPENING) + **Stock history** view → [Section 5](API_DOCS.md#5-inventory)

### Customers
- **Customer list** (search by name/mobile) + **Add/Edit**
- **Customer detail**: outstanding balance, ledger/transaction history, purchase history → [Section 6](API_DOCS.md#6-customer)

### Purchase
- **Supplier list** + **Add/Edit**
- **Purchase entry list** + **New purchase** form (pick supplier, add items, stock auto-increases)
- **Purchase detail**: a "Return Items" action lets the owner pick specific line items + quantity to send back to the supplier (defective/wrong goods) → this hits the new **Purchase Return** endpoints
- **Purchase returns list** → all under [Section 8](API_DOCS.md#8-purchase)

### Expenses
- **Expense list** + **Add expense** (with receipt image upload) + **Categories** → [Section 9](API_DOCS.md#9-expense)

### Reports (mostly read-only screens with a date-range picker)
- Sales, Purchases, Expenses, Profit & Loss, Stock → [Section 11](API_DOCS.md#11-reports)
- **GST Report**: taxable amount, CGST/SGST/IGST breakdown, GST-vs-non-GST invoice split, net GST payable (output − input) — useful for the shop owner's monthly GSTR filing prep
- **Deleted Bills Report**: audit view of soft-deleted invoices with reasons, for a date range

### Shop Settings
- Shop profile (name, GSTIN, PAN, address, **state** — required for correct GST calculation, logo upload), invoice number prefix → [Section 2](API_DOCS.md#2-shop)
- Subscription status + plan + renew button → [Section 3](API_DOCS.md#3-subscription)
- Trusted devices list (remove a device to force OTP on its next login) → [Section 1](API_DOCS.md#1-authentication)

### Admin (separate app/route-group, `ADMIN` role only)
- Shop list (active/expired/blocked), shop detail, subscription overrides, revenue/payment overview → [Section 12](API_DOCS.md#12-admin)

---

## 4. A few things to get right in the UI

- **GST invoice toggle**: when off, hide GST%/HSN columns entirely in the billing form — non-GST bills should look like a plain cash memo.
- **Place of Supply**: only matters for GST invoices. Default it to the shop's own state (from the Shop Settings profile) so most bills need zero extra input; only change it for out-of-state customers.
- **Money formatting**: all amounts from the API are plain numbers (e.g. `560.00`) — format with `₹` and Indian digit grouping (`₹1,25,000.00`) on the frontend.
- **Pagination**: list endpoints return `{ content, page, size, totalElements, totalPages, first, last }` — build one reusable pagination component/hook and reuse it everywhere (invoices, products, purchases, customers, expenses, returns all follow this exact shape).
- **Standard response envelope**: every response is `{ success, message, data, timestamp }` on success, or `{ success: false, message, errorCode, timestamp }` on error — build one API client wrapper that unwraps this and throws on `success: false`, so screens just deal with `data`.

---

## 5. Quick manual testing without a frontend yet

Useful while backend and frontend are being built in parallel:
- **Swagger UI** (`/api/swagger-ui.html`) — click-through testing of every endpoint, no token-copying needed once you authorize once at the top.
- **curl** — see the request examples throughout [API_DOCS.md](API_DOCS.md); just add `-H "Authorization: Bearer $TOKEN"`.
- Import the OpenAPI spec (`/api/api-docs`) into Postman/Insomnia for a ready-made collection.
