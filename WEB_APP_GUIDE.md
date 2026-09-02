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

   **If Postgres fails to start** with `port is already allocated` / `address already in use` (common if you already have a Postgres on 5432, or after a Docker Desktop restart leaves a stale port binding): add `DB_HOST_PORT=5433` (or any free port) to your `.env` and re-run `docker-compose up -d`. This only changes the port your *host machine* uses to reach Postgres — the app container still talks to it internally on 5432, so nothing else needs to change.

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

---

## 6. Backend fixes log

Bugs the frontend team found while integrating, and their resolution — check here before writing a workaround, in case it's already fixed on `main`/your local rebuild.

### Fixed — `GET /v1/shop/me`, `GET /v1/subscription/me`, `GET /v1/subscription/plans` returned 500 after the first call
**Symptom:** First call after login/server-restart returned `200`; every call after that returned `500` for the same shop.
**Cause:** These three endpoints are Redis-cached (`@Cacheable`). Their response DTOs (`ShopResponse`, `SubscriptionResponse`, `SubscriptionPlanResponse`) only had a Lombok `@Builder`, no default/all-args constructor — Jackson can serialize a class like that (via getters) but cannot deserialize it back, so reading the *cached* copy on the 2nd+ call failed. `subscription/plans` additionally used `Stream.toList()` (an immutable list type) instead of `Collectors.toList()`, which the Redis serializer's type metadata couldn't round-trip either.
**Fix:** Added `@NoArgsConstructor @AllArgsConstructor` to all three DTOs, switched the plans list to `Collectors.toList()`. Verified by calling each endpoint 3× in a row against the real Docker/Redis stack — all `200` now.
**If you still see this:** you're probably hitting a stale pre-fix cache entry, not the bug again — rebuild the app container (`docker compose up -d --build app`) and flush Redis (`docker exec dukaanx-redis redis-cli -a redis123 FLUSHALL`) once, then retest. No frontend-side retry/workaround needed going forward.

---

## 7. Frontend integration notes

Things that look like backend bugs when you first hit them, but are actually intentional API design — found during real end-to-end testing of the Customer + Billing screens.

### Blank optional fields must be omitted, not sent as `""`
Fields like `gstNumber` and `pincode` are validated with a `@Pattern` regex when present (e.g. GST number format). An empty string still counts as "present" as far as validation is concerned, so it gets matched against the regex and rejected with a `422`. **Before submitting a form, strip out any optional field that's blank** rather than sending `""` — omit the key entirely (or send `null`) instead.

### Linking an invoice to a customer is opt-in — there's no auto-match by mobile number
`POST /v1/billing/invoices` accepts a free-text `customerName` / `customerMobile` (for walk-in/one-off sales) **or** a `customerId` (to link to a saved customer). The backend does **not** look up an existing customer by matching mobile number — if you only send the free-text fields, the invoice is a standalone walk-in sale even if that mobile number matches a saved customer. This is by design: it keeps quick cash sales frictionless.

**What this means for the UI:** the "New Bill" screen needs an explicit "Existing customer?" picker (search by name/mobile → sets `customerId`) alongside the free-text walk-in fields. Without it, the Customers module's core features — outstanding balance and ledger — will never populate, because no invoice ever gets linked to a customer record. Verified end-to-end: create customer → pick them via `customerId` in New Bill → partial payment → outstanding balance appears correctly on customer detail/list → delete is correctly blocked while balance is owed → Record Payment zeroes it out with both entries on the ledger → the outstanding-only filter drops them once paid.
