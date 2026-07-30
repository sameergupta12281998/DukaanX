# DukaanX — API Reference

> Base URL: `http://localhost:8080/api`  
> All protected endpoints require: `Authorization: Bearer <access_token>`  
> Standard response wrapper: `{ "success": true/false, "message": "...", "data": {...}, "timestamp": "..." }`

---

## Table of Contents

1. [Authentication](#1-authentication)
2. [Shop](#2-shop)
3. [Subscription](#3-subscription) *(coming soon)*
4. [Payment / Razorpay](#4-payment--razorpay) *(coming soon)*
5. [Inventory](#5-inventory)
6. [Customer](#6-customer)
7. [Billing](#7-billing)
8. [Purchase](#8-purchase)
9. [Expense](#9-expense)
10. [Dashboard](#10-dashboard)
11. [Reports](#11-reports)
12. [Admin](#12-admin)

---

## 1. Authentication

Base path: `/v1/auth`

---

### POST `/v1/auth/register`
Register a new shop owner account.

**Auth:** None  
**Request Body:**
```json
{
  "username": "myshop",
  "email": "owner@myshop.com",
  "mobile": "9876543210",
  "password": "Secret@123",
  "shopName": "My Garment Shop",
  "ownerName": "Ramesh Kumar"
}
```

**Validation:**
| Field | Rules |
|---|---|
| username | Required, 3–50 chars, alphanumeric + underscore only |
| email | Required, valid email, max 150 chars |
| mobile | Required, valid Indian mobile (starts 6–9, 10 digits) |
| password | Required, 8–100 chars, must have uppercase + lowercase + digit + special char |
| shopName | Required, 2–100 chars |
| ownerName | Required, 2–100 chars |

**Response `201`:**
```json
{
  "success": true,
  "message": "Account created successfully",
  "data": {
    "accessToken": "eyJ...",
    "refreshToken": "eyJ...",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "userId": "uuid",
    "shopId": "uuid",
    "username": "myshop",
    "email": "owner@myshop.com",
    "role": "SHOP_OWNER",
    "requiresDeviceVerification": false
  }
}
```

---

### POST `/v1/auth/login`
Login with username and password.

**Auth:** None  
**Request Body:**
```json
{
  "username": "myshop",
  "password": "Secret@123",
  "deviceId": "optional-unique-device-id",
  "deviceName": "My Android Phone",
  "userAgent": "Mozilla/5.0 ..."
}
```

**Validation:**
| Field | Rules |
|---|---|
| username | Required |
| password | Required |
| deviceId | Optional — unique identifier for the device |
| deviceName | Optional — human-readable device name |
| userAgent | Optional — passed automatically by browsers |

**Response `200` — trusted device (direct login):**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "eyJ...",
    "refreshToken": "eyJ...",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "userId": "uuid",
    "shopId": "uuid",
    "username": "myshop",
    "role": "SHOP_OWNER",
    "requiresDeviceVerification": false
  }
}
```

**Response `200` — new/untrusted device (OTP required):**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "requiresDeviceVerification": true,
    "deviceVerificationToken": "uuid-token",
    "tokenType": "Bearer",
    "expiresIn": 0
  }
}
```

---

### POST `/v1/auth/device/verify-otp`
Verify OTP sent to mobile for a new device. Marks device as trusted and returns tokens.

**Auth:** None  
**Request Body:**
```json
{
  "deviceVerificationToken": "uuid-token-from-login-response",
  "otp": "123456",
  "deviceId": "optional-device-id",
  "deviceName": "My Laptop"
}
```

**Validation:**
| Field | Rules |
|---|---|
| deviceVerificationToken | Required |
| otp | Required, exactly 6 digits |
| deviceId | Optional |
| deviceName | Optional |

**Response `200`:**
```json
{
  "success": true,
  "message": "Device verified successfully",
  "data": {
    "accessToken": "eyJ...",
    "refreshToken": "eyJ...",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "userId": "uuid",
    "shopId": "uuid",
    "username": "myshop",
    "role": "SHOP_OWNER",
    "requiresDeviceVerification": false
  }
}
```

---

### POST `/v1/auth/refresh-token`
Get a new access token using a refresh token.

**Auth:** None  
**Request Body:**
```json
{
  "refreshToken": "eyJ..."
}
```

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJ...",
    "refreshToken": "eyJ...",
    "tokenType": "Bearer",
    "expiresIn": 86400
  }
}
```

---

### POST `/v1/auth/logout`
Logout and invalidate both access and refresh tokens.

**Auth:** Required  
**Request Body:** None  
**Response `200`:**
```json
{
  "success": true,
  "message": "Logged out successfully"
}
```

---

### POST `/v1/auth/forgot-password`
Send a 6-digit OTP to the registered mobile number.

**Auth:** None  
**Request Body:**
```json
{
  "mobile": "9876543210"
}
```

**Response `200`:**
```json
{
  "success": true,
  "message": "OTP sent to your registered mobile number"
}
```

---

### POST `/v1/auth/reset-password`
Reset password using mobile OTP.

**Auth:** None  
**Request Body:**
```json
{
  "mobile": "9876543210",
  "otp": "123456",
  "newPassword": "NewSecret@123"
}
```

**Validation:**
| Field | Rules |
|---|---|
| mobile | Required, valid Indian mobile |
| otp | Required, exactly 6 digits |
| newPassword | Required, 8–100 chars, must have uppercase + lowercase + digit + special char |

**Response `200`:**
```json
{
  "success": true,
  "message": "Password reset successfully"
}
```

---

### POST `/v1/auth/change-password`
Change password while logged in.

**Auth:** Required  
**Request Body:**
```json
{
  "currentPassword": "OldSecret@123",
  "newPassword": "NewSecret@456"
}
```

**Response `200`:**
```json
{
  "success": true,
  "message": "Password changed successfully"
}
```

---

### POST `/v1/auth/verify-email`
Verify email address using the token sent via email.

**Auth:** None  
**Request Body:**
```json
{
  "token": "uuid-email-verification-token"
}
```

**Response `200`:**
```json
{
  "success": true,
  "message": "Email verified successfully"
}
```

---

### POST `/v1/auth/resend-verification`
Resend email verification link.

**Auth:** Required  
**Request Body:** None  
**Response `200`:**
```json
{
  "success": true,
  "message": "Verification email sent successfully"
}
```

---

### GET `/v1/auth/devices`
List all trusted devices for the current user.

**Auth:** Required  
**Response `200`:**
```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "deviceId": "device-fingerprint",
      "deviceName": "My Android Phone",
      "operatingSystem": "Android",
      "browser": "Chrome Mobile",
      "ipAddress": "103.x.x.x",
      "lastLoginAt": "2026-06-30T10:00:00Z",
      "createdAt": "2026-06-01T08:00:00Z",
      "active": true
    }
  ]
}
```

---

### DELETE `/v1/auth/devices/{deviceId}`
Remove a trusted device. That device will need OTP again on next login.

**Auth:** Required  
**Path Params:**
| Param | Type | Description |
|---|---|---|
| deviceId | UUID | ID of the trusted device to remove |

**Response `200`:**
```json
{
  "success": true,
  "message": "Device removed successfully"
}
```

---

## 2. Shop

Base path: `/v1/shop`  
**Auth:** Required for all endpoints.

---

### GET `/v1/shop/me`
Get the current shop owner's shop details.

**Role:** SHOP_OWNER  
**Response `200`:**
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "userId": "uuid",
    "shopName": "My Garment Shop",
    "ownerName": "Ramesh Kumar",
    "businessName": "RK Traders",
    "gstNumber": "27AAPFU0939F1ZV",
    "panNumber": "AAPFU0939F",
    "email": "owner@myshop.com",
    "mobile": "9876543210",
    "address": "123 Main Street",
    "city": "Mumbai",
    "state": "Maharashtra",
    "pincode": "400001",
    "logoUrl": "/uploads/logos/shop_uuid_timestamp.jpg",
    "currency": "INR",
    "timezone": "Asia/Kolkata",
    "invoicePrefix": "INV",
    "invoiceCounter": 42,
    "status": "ACTIVE",
    "createdAt": "2026-06-01T08:00:00Z",
    "updatedAt": "2026-06-30T10:00:00Z"
  }
}
```

---

### PUT `/v1/shop/me`
Update shop profile details.

**Role:** SHOP_OWNER  
**Request Body:**
```json
{
  "shopName": "My Garment Shop",
  "ownerName": "Ramesh Kumar",
  "businessName": "RK Traders",
  "gstNumber": "27AAPFU0939F1ZV",
  "panNumber": "AAPFU0939F",
  "email": "owner@myshop.com",
  "mobile": "9876543210",
  "address": "123 Main Street",
  "city": "Mumbai",
  "state": "Maharashtra",
  "pincode": "400001"
}
```

**Validation:**
| Field | Rules |
|---|---|
| shopName | Required, 2–150 chars |
| ownerName | Required, 2–100 chars |
| businessName | Optional, max 150 chars |
| gstNumber | Optional, must match GST format `^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$` |
| panNumber | Optional, must match PAN format `^[A-Z]{5}[0-9]{4}[A-Z]$` |
| email | Optional, valid email |
| mobile | Required, valid Indian mobile |
| address | Optional, max 500 chars |
| city | Optional, max 100 chars |
| state | Optional, max 100 chars |
| pincode | Optional, 6-digit Indian pincode |

**Response `200`:** Same as `GET /v1/shop/me`

---

### PUT `/v1/shop/me/invoice-settings`
Update invoice number prefix.

**Role:** SHOP_OWNER  
**Request Body:**
```json
{
  "invoicePrefix": "BILL"
}
```

**Validation:**
| Field | Rules |
|---|---|
| invoicePrefix | Required, 1–20 chars, alphanumeric + `/` + `-` only |

**Response `200`:** Same as `GET /v1/shop/me`

---

### POST `/v1/shop/me/logo`
Upload shop logo. Multipart form upload.

**Role:** SHOP_OWNER  
**Content-Type:** `multipart/form-data`  
**Form Params:**
| Param | Type | Rules |
|---|---|---|
| file | File | Required, JPEG/PNG/WebP only, max 2MB |

**Response `200`:**
```json
{
  "success": true,
  "message": "Logo uploaded successfully",
  "data": "/uploads/logos/shop_uuid_1234567890.jpg"
}
```

---

### DELETE `/v1/shop/me/logo`
Remove the current shop logo.

**Role:** SHOP_OWNER  
**Response `200`:**
```json
{
  "success": true,
  "message": "Logo deleted successfully"
}
```

---

### GET `/v1/shop` *(Admin)*
List all shops with pagination, status filter, and keyword search.

**Role:** ADMIN  
**Query Params:**
| Param | Type | Default | Description |
|---|---|---|---|
| status | String | — | Filter by `ACTIVE`, `BLOCKED`, or `SUSPENDED` |
| keyword | String | — | Search by shop name, owner name, mobile, or email |
| page | int | 0 | Page number (0-indexed) |
| size | int | 20 | Page size (max 100) |
| sortBy | String | `createdAt` | Sort field |
| sortDir | String | `desc` | `asc` or `desc` |

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": "uuid",
        "shopName": "My Garment Shop",
        "ownerName": "Ramesh Kumar",
        "mobile": "9876543210",
        "email": "owner@myshop.com",
        "status": "ACTIVE",
        "subscriptionStatus": null,
        "subscriptionEndDate": null,
        "createdAt": "2026-06-01T08:00:00Z"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 150,
    "totalPages": 8,
    "first": true,
    "last": false
  }
}
```

---

### GET `/v1/shop/{shopId}` *(Admin)*
Get any shop by ID.

**Role:** ADMIN  
**Path Params:**
| Param | Type | Description |
|---|---|---|
| shopId | UUID | Shop ID |

**Response `200`:** Same as `GET /v1/shop/me`

---

### PATCH `/v1/shop/{shopId}/status` *(Admin)*
Change a shop's status.

**Role:** ADMIN  
**Path Params:**
| Param | Type | Description |
|---|---|---|
| shopId | UUID | Shop ID |

**Query Params:**
| Param | Type | Values |
|---|---|---|
| status | String | `ACTIVE`, `BLOCKED`, `SUSPENDED` |

**Response `200`:**
```json
{
  "success": true,
  "message": "Shop status updated to: BLOCKED"
}
```

---

## 3. Subscription

Base path: `/v1/subscription`  
**Auth:** Required for all except `/plans`.

---

### GET `/v1/subscription/plans`
Get all active subscription plans.

**Auth:** None  
**Response `200`:**
```json
{
  "success": true,
  "data": [
    {
      "id": "uuid",
      "name": "Starter",
      "price": 49.00,
      "currency": "INR",
      "durationDays": 30,
      "description": "Starter plan for small shops"
    },
    {
      "id": "uuid",
      "name": "Business",
      "price": 99.00,
      "currency": "INR",
      "durationDays": 30,
      "description": "Business plan for growing shops"
    }
  ]
}
```

---

### GET `/v1/subscription/me`
Get the current shop owner's active subscription.

**Role:** SHOP_OWNER  
**Response `200`:**
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "shopId": "uuid",
    "plan": {
      "id": "uuid",
      "name": "Starter",
      "price": 49.00,
      "currency": "INR",
      "durationDays": 30
    },
    "status": "ACTIVE",
    "startDate": "2026-06-01",
    "endDate": "2026-07-01",
    "trialEndDate": "2026-06-15",
    "autoRenew": false,
    "active": true,
    "expired": false,
    "daysRemaining": 1,
    "createdAt": "2026-06-01T08:00:00Z",
    "updatedAt": "2026-06-30T10:00:00Z"
  }
}
```

**Subscription statuses:**
| Status | Meaning |
|---|---|
| `TRIAL` | 14-day free trial (created on registration) |
| `ACTIVE` | Paid and active |
| `EXPIRED` | End date passed — read-only mode |
| `PENDING_PAYMENT` | Renewal initiated, awaiting Razorpay payment |

---

### POST `/v1/subscription/renew`
Initiate subscription renewal. Returns the selected plan details; use the plan price to create a Razorpay order via `/v1/payments/create-order`.

**Role:** SHOP_OWNER  
**Request Body:**
```json
{
  "planId": "uuid-of-plan"
}
```

**Validation:**
| Field | Rules |
|---|---|
| planId | Required, must be a valid active plan UUID |

**Response `200`:**
```json
{
  "success": true,
  "message": "Renewal initiated. Proceed to payment.",
  "data": {
    "id": "uuid",
    "shopId": "uuid",
    "plan": {
      "id": "uuid",
      "name": "Business",
      "price": 99.00,
      "currency": "INR",
      "durationDays": 30
    },
    "status": "PENDING_PAYMENT",
    "startDate": "2026-06-01",
    "endDate": "2026-07-01",
    "active": true,
    "expired": false,
    "daysRemaining": 1
  }
}
```

**Flow after this call:**
1. Call `POST /v1/payments/create-order` with `planId`
2. Complete payment on frontend using Razorpay SDK
3. Call `POST /v1/payments/verify` to confirm payment
4. Subscription status changes to `ACTIVE` automatically

---

### GET `/v1/subscription/{shopId}` *(Admin)*
Get subscription details for any shop.

**Role:** ADMIN  
**Path Params:**
| Param | Type | Description |
|---|---|---|
| shopId | UUID | Target shop ID |

**Response `200`:** Same as `GET /v1/subscription/me`

---

## 4. Payment / Razorpay

Base path: `/v1/payments`  
**Used only for subscription payments. Never for customer billing.**

---

### POST `/v1/payments/create-order`
Create a Razorpay order for subscription renewal. Call this after `/v1/subscription/renew`.

**Auth:** Required | **Role:** SHOP_OWNER  
**Request Body:**
```json
{
  "planId": "uuid-of-plan"
}
```

**Validation:**
| Field | Rules |
|---|---|
| planId | Required UUID |

**Response `200`:**
```json
{
  "success": true,
  "message": "Order created",
  "data": {
    "paymentId": "uuid",
    "razorpayOrderId": "order_xyz123",
    "amount": 99.00,
    "currency": "INR",
    "planName": "Business",
    "razorpayKeyId": "rzp_live_xxxxxxxxxxxx"
  }
}
```

**Frontend flow after this:**
```js
const options = {
  key: data.razorpayKeyId,
  amount: data.amount * 100,
  currency: data.currency,
  order_id: data.razorpayOrderId,
  handler: function(response) {
    // Call POST /v1/payments/verify with response
  }
};
new Razorpay(options).open();
```

---

### POST `/v1/payments/verify`
Verify payment signature and activate the subscription.

**Auth:** Required | **Role:** SHOP_OWNER  
**Request Body:**
```json
{
  "razorpayOrderId": "order_xyz123",
  "razorpayPaymentId": "pay_abc456",
  "razorpaySignature": "hmac_sha256_hex_string"
}
```

**Validation:**
| Field | Rules |
|---|---|
| razorpayOrderId | Required |
| razorpayPaymentId | Required |
| razorpaySignature | Required |

**Response `200`:**
```json
{
  "success": true,
  "message": "Payment verified. Subscription activated.",
  "data": {
    "id": "uuid",
    "shopId": "uuid",
    "planName": "Business",
    "amount": 99.00,
    "currency": "INR",
    "status": "CAPTURED",
    "razorpayOrderId": "order_xyz123",
    "razorpayPaymentId": "pay_abc456",
    "paidAt": "2026-06-30T10:00:00Z",
    "createdAt": "2026-06-30T09:55:00Z"
  }
}
```

**Payment statuses:**
| Status | Meaning |
|---|---|
| `PENDING` | Order created, payment not yet made |
| `CAPTURED` | Payment successful and verified |
| `FAILED` | Payment failed or signature invalid |

---

### POST `/v1/payments/webhook`
Razorpay webhook endpoint. **No authentication** — verified by HMAC signature in header.

**Auth:** None (signature-verified)  
**Headers:**
| Header | Description |
|---|---|
| `X-Razorpay-Signature` | HMAC-SHA256 of payload with webhook secret |

**Request Body:** Raw JSON from Razorpay  

**Handled events:**
| Event | Action |
|---|---|
| `payment.captured` | Activates subscription if not already captured |
| `payment.failed` | Marks payment as FAILED with error reason |

**Response `200`:**
```json
{ "success": true, "message": "Webhook processed" }
```

---

### GET `/v1/payments/history`
Get payment history for the current shop.

**Auth:** Required | **Role:** SHOP_OWNER  
**Query Params:**
| Param | Type | Default | Description |
|---|---|---|---|
| page | int | 0 | Page number |
| size | int | 20 | Page size (max 100) |

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": "uuid",
        "shopId": "uuid",
        "planName": "Starter",
        "amount": 49.00,
        "currency": "INR",
        "status": "CAPTURED",
        "razorpayOrderId": "order_xyz123",
        "razorpayPaymentId": "pay_abc456",
        "paidAt": "2026-06-01T10:00:00Z",
        "createdAt": "2026-06-01T09:55:00Z"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 3,
    "totalPages": 1,
    "first": true,
    "last": true
  }
}
```

---

### GET `/v1/payments` *(Admin)*
List all payments across all shops.

**Auth:** Required | **Role:** ADMIN  
**Query Params:**
| Param | Type | Default | Description |
|---|---|---|---|
| status | String | — | Filter: `PENDING`, `CAPTURED`, `FAILED` |
| page | int | 0 | Page number |
| size | int | 20 | Page size (max 100) |

**Response `200`:** Same paginated structure as above.

---

### GET `/v1/payments/{shopId}/history` *(Admin)*
Get payment history for any specific shop.

**Auth:** Required | **Role:** ADMIN  
**Path Params:**
| Param | Type | Description |
|---|---|---|
| shopId | UUID | Target shop ID |

**Query Params:** `page`, `size` (same as above)  
**Response `200`:** Same paginated structure as above.

---

## 5. Inventory

Base path: `/v1/inventory`  
**Auth:** Required | **Role:** SHOP_OWNER for all endpoints.  
**Note:** Write operations require an active subscription (enforced by SubscriptionGuard).

---

### GET `/v1/inventory/categories`
List all product categories for the shop.

**Response `200`:**
```json
{
  "success": true,
  "data": [
    { "id": "uuid", "name": "Electronics", "description": "Electronic items", "createdAt": "..." },
    { "id": "uuid", "name": "Clothing", "description": null, "createdAt": "..." }
  ]
}
```

---

### POST `/v1/inventory/categories`
Create a new category.

**Request Body:**
```json
{ "name": "Electronics", "description": "Electronic items and accessories" }
```

**Validation:**
| Field | Rules |
|---|---|
| name | Required, 1–100 chars, unique within shop (case-insensitive) |
| description | Optional, max 500 chars |

**Response `201`:**
```json
{ "success": true, "message": "Category created", "data": { "id": "uuid", "name": "Electronics", "description": "...", "createdAt": "..." } }
```

---

### PUT `/v1/inventory/categories/{categoryId}`
Update a category.

**Path Params:** `categoryId` (UUID)  
**Request Body:** Same as POST  
**Response `200`:** Same as POST response

---

### DELETE `/v1/inventory/categories/{categoryId}`
Soft-delete a category.

**Response `200`:**
```json
{ "success": true, "message": "Category deleted" }
```

---

### GET `/v1/inventory/brands`
List all brands for the shop.

**Response `200`:**
```json
{
  "success": true,
  "data": [
    { "id": "uuid", "name": "Samsung", "description": "Samsung products", "createdAt": "..." }
  ]
}
```

---

### POST `/v1/inventory/brands`
Create a new brand.

**Request Body:**
```json
{ "name": "Samsung", "description": "Samsung electronics" }
```

**Validation:** Same as category (name required, unique within shop)  
**Response `201`:** Same structure.

---

### PUT `/v1/inventory/brands/{brandId}`
Update a brand.

**Response `200`:** Same as POST response.

---

### DELETE `/v1/inventory/brands/{brandId}`
Soft-delete a brand.

**Response `200`:**
```json
{ "success": true, "message": "Brand deleted" }
```

---

### GET `/v1/inventory/products`
List products with optional filters and full-text search.

**Query Params:**
| Param | Type | Default | Description |
|---|---|---|---|
| categoryId | UUID | — | Filter by category |
| brandId | UUID | — | Filter by brand |
| active | boolean | — | Filter by active status |
| keyword | String | — | Search by name/barcode/SKU (GIN trigram index) |
| page | int | 0 | Page number |
| size | int | 20 | Max 100 |
| sortBy | String | `name` | Sort field |
| sortDir | String | `asc` | `asc` / `desc` |

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": "uuid",
        "name": "Samsung Galaxy M14",
        "sku": "MOB-0042",
        "barcode": "8901234567890",
        "categoryId": "uuid",
        "categoryName": "Mobiles",
        "brandId": "uuid",
        "brandName": "Samsung",
        "unit": "PCS",
        "purchasePrice": 10500.00,
        "sellingPrice": 12999.00,
        "mrp": 13999.00,
        "gstPercentage": 18.00,
        "stock": 25,
        "lowStockAlert": 5,
        "lowStock": false,
        "imageUrl": "/uploads/products/uuid.jpg",
        "description": "Samsung Galaxy M14 5G",
        "active": true,
        "createdAt": "2026-06-01T08:00:00Z"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 120,
    "totalPages": 6,
    "first": true,
    "last": false
  }
}
```

---

### POST `/v1/inventory/products`
Create a new product.

**Request Body:**
```json
{
  "name": "Samsung Galaxy M14",
  "sku": "MOB-0042",
  "barcode": "8901234567890",
  "categoryId": "uuid",
  "brandId": "uuid",
  "unit": "PCS",
  "purchasePrice": 10500.00,
  "sellingPrice": 12999.00,
  "mrp": 13999.00,
  "gstPercentage": 18.00,
  "openingStock": 25,
  "lowStockAlert": 5,
  "description": "Samsung Galaxy M14 5G",
  "active": true
}
```

**Validation:**
| Field | Rules |
|---|---|
| name | Required, 1–200 chars |
| unit | Required (PCS, KG, L, M, etc.) |
| purchasePrice | Required, ≥ 0 |
| sellingPrice | Required, ≥ 0 |
| gstPercentage | Required, 0/5/12/18/28 |
| barcode | Optional, unique within shop |
| openingStock | Optional, default 0 |

**Response `201`:** Same as GET product response wrapped in ApiResponse.

---

### GET `/v1/inventory/products/{productId}`
Get a single product by ID.

**Response `200`:** Product object (same as above)

---

### PUT `/v1/inventory/products/{productId}`
Update a product (does not change stock — use stock adjust endpoint).

**Request Body:** Same as POST  
**Response `200`:** Updated product object.

---

### DELETE `/v1/inventory/products/{productId}`
Soft-delete a product.

**Response `200`:**
```json
{ "success": true, "message": "Product deleted" }
```

---

### GET `/v1/inventory/products/barcode/{barcode}`
Look up a product by barcode. Used by barcode scanner in billing.

**Path Params:** `barcode` (String)  
**Response `200`:** Product object (same structure as list item).

---

### GET `/v1/inventory/products/low-stock`
Get all products where current stock ≤ low stock alert threshold.

**Response `200`:**
```json
{
  "success": true,
  "data": [
    { "id": "uuid", "name": "Samsung Galaxy M14", "stock": 2, "lowStockAlert": 5, "lowStock": true }
  ]
}
```

---

### POST `/v1/inventory/products/{productId}/image`
Upload a product image (JPEG/PNG/WebP, max 2MB).

**Content-Type:** `multipart/form-data`  
**Form Params:** `file` (File)  
**Response `200`:**
```json
{ "success": true, "message": "Image uploaded", "data": "/uploads/products/uuid_ts.jpg" }
```

---

### POST `/v1/inventory/products/{productId}/stock/adjust`
Manually adjust product stock. Used for corrections, damage, opening stock, etc.

**Request Body:**
```json
{
  "type": "ADD",
  "quantity": 10,
  "reason": "Opening stock",
  "notes": "Initial stock entry"
}
```

**Adjustment types:**
| Type | Effect |
|---|---|
| `ADD` | Increase stock |
| `REMOVE` | Decrease stock (throws if insufficient) |
| `DAMAGE` | Decrease stock (records as damaged) |
| `RETURN` | Increase stock (returned goods) |
| `OPENING` | Set initial stock level |

**Response `200`:** Updated product object.

---

### GET `/v1/inventory/products/{productId}/stock/history`
Get stock movement history for a product.

**Query Params:** `page` (default 0), `size` (default 20)  
**Response `200`:**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": "uuid",
        "type": "REMOVE",
        "quantity": 2,
        "stockBefore": 27,
        "stockAfter": 25,
        "reason": "INVOICE",
        "referenceId": "uuid-of-invoice",
        "notes": "Sold via invoice INV-00042",
        "createdAt": "2026-06-30T10:00:00Z"
      }
    ],
    "page": 0, "size": 20, "totalElements": 45, "totalPages": 3, "first": true, "last": false
  }
}
```

---

## 6. Customer

Base path: `/v1/customers`  
**Auth:** Required | **Role:** SHOP_OWNER

---

### GET `/v1/customers`
List customers with pagination and search.

**Query Params:**
| Param | Type | Default | Description |
|---|---|---|---|
| keyword | String | — | Search by name / mobile / email |
| hasOutstanding | boolean | — | Filter to customers with pending balance |
| page | int | 0 | Page number |
| size | int | 20 | Max 100 |
| sortBy | String | `name` | Sort field |
| sortDir | String | `asc` | `asc` / `desc` |

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": "uuid",
        "name": "Suresh Patel",
        "mobile": "9988776655",
        "email": "suresh@example.com",
        "city": "Surat",
        "totalPurchase": 45000.00,
        "outstandingBalance": 5000.00,
        "createdAt": "2026-06-01T08:00:00Z"
      }
    ],
    "page": 0, "size": 20, "totalElements": 85, "totalPages": 5, "first": true, "last": false
  }
}
```

---

### POST `/v1/customers`
Add a new customer.

**Request Body:**
```json
{
  "name": "Suresh Patel",
  "mobile": "9988776655",
  "email": "suresh@example.com",
  "address": "12 Gandhi Road",
  "city": "Surat",
  "state": "Gujarat",
  "pincode": "395001",
  "gstNumber": "24AAPFU0939F1ZV",
  "notes": "Wholesale buyer, prefers monthly billing"
}
```

**Validation:**
| Field | Rules |
|---|---|
| name | Required, 2–150 chars |
| mobile | Required, valid Indian mobile, unique within shop |
| email | Optional, valid email |
| gstNumber | Optional, valid GST format |

**Response `201`:** Full customer object (see below).

---

### GET `/v1/customers/{customerId}`
Get a single customer's full profile.

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "shopId": "uuid",
    "name": "Suresh Patel",
    "mobile": "9988776655",
    "email": "suresh@example.com",
    "address": "12 Gandhi Road",
    "city": "Surat",
    "state": "Gujarat",
    "pincode": "395001",
    "gstNumber": "24AAPFU0939F1ZV",
    "notes": "Wholesale buyer",
    "totalPurchase": 45000.00,
    "outstandingBalance": 5000.00,
    "active": true,
    "createdAt": "2026-06-01T08:00:00Z",
    "updatedAt": "2026-06-30T10:00:00Z"
  }
}
```

---

### PUT `/v1/customers/{customerId}`
Update customer details.

**Request Body:** Same as POST  
**Response `200`:** Updated customer object.

---

### DELETE `/v1/customers/{customerId}`
Soft-delete a customer.

**Response `200`:**
```json
{ "success": true, "message": "Customer deleted" }
```

---

### GET `/v1/customers/{customerId}/ledger`
Get paginated transaction ledger for a customer (all sales, payments, returns).

**Query Params:** `page` (default 0), `size` (default 20)  
**Response `200`:**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": "uuid",
        "transactionType": "SALE",
        "amount": 5000.00,
        "balance": 5000.00,
        "description": "Invoice INV-00042",
        "referenceType": "INVOICE",
        "referenceId": "uuid-of-invoice",
        "transactionDate": "2026-06-25"
      },
      {
        "id": "uuid",
        "transactionType": "PAYMENT",
        "amount": 2000.00,
        "balance": 3000.00,
        "description": "Cash payment received",
        "referenceType": "PAYMENT",
        "referenceId": null,
        "transactionDate": "2026-06-28"
      }
    ],
    "page": 0, "size": 20, "totalElements": 10, "totalPages": 1, "first": true, "last": true
  }
}
```

---

### POST `/v1/customers/{customerId}/payment`
Record a manual payment from a customer (reduces outstanding balance).

**Request Body:**
```json
{
  "amount": 2000.00,
  "paymentMode": "CASH",
  "description": "Cash payment received",
  "transactionDate": "2026-06-28"
}
```

**Validation:**
| Field | Rules |
|---|---|
| amount | Required, > 0 |
| paymentMode | Required: CASH, CARD, UPI, BANK_TRANSFER, CHEQUE |
| transactionDate | Required, not future |

**Response `200`:** Updated customer object with new outstanding balance.

---

### GET `/v1/customers/outstanding`
Get all customers with an outstanding balance > 0.

**Query Params:** `page` (default 0), `size` (default 20)  
**Response `200`:** Same paginated structure as customer list.

---

## 7. Billing

Base path: `/v1/billing`  
**Auth:** Required | **Role:** SHOP_OWNER  
**Note:** All write operations require an active subscription.

---

### GET `/v1/billing/invoices`
List invoices with filters.

**Query Params:**
| Param | Type | Default | Description |
|---|---|---|---|
| customerId | UUID | — | Filter by customer |
| status | String | — | DRAFT / ISSUED / PARTIALLY_PAID / PAID / CANCELLED |
| startDate | String | — | `yyyy-MM-dd` |
| endDate | String | — | `yyyy-MM-dd` |
| keyword | String | — | Search by invoice number / customer name |
| gstInvoice | boolean | — | Filter GST vs non-GST |
| page | int | 0 | Page number |
| size | int | 20 | Max 100 |
| sortBy | String | `invoiceDate` | Sort field |
| sortDir | String | `desc` | `asc` / `desc` |

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": "uuid",
        "invoiceNumber": "INV-00042",
        "customerName": "Suresh Patel",
        "customerMobile": "9988776655",
        "invoiceDate": "2026-06-30",
        "grandTotal": 11800.00,
        "paidAmount": 6800.00,
        "balanceAmount": 5000.00,
        "status": "PARTIALLY_PAID",
        "gstInvoice": true,
        "itemCount": 3,
        "createdAt": "2026-06-30T10:00:00Z"
      }
    ],
    "page": 0, "size": 20, "totalElements": 42, "totalPages": 3, "first": true, "last": false
  }
}
```

---

### POST `/v1/billing/invoices`
Create a new invoice/bill.

**Request Body:**
```json
{
  "customerId": "uuid-or-null",
  "customerName": "Walk-in Customer",
  "customerMobile": "9876543210",
  "customerGst": null,
  "placeOfSupply": "Maharashtra",
  "invoiceDate": "2026-06-30",
  "dueDate": "2026-07-15",
  "gstInvoice": false,
  "paymentMode": "CASH",
  "paidAmount": 11800.00,
  "notes": "Thank you for shopping!",
  "items": [
    {
      "productId": "uuid-or-null",
      "productName": "Samsung Galaxy M14",
      "unit": "PCS",
      "barcode": "8901234567890",
      "quantity": 1,
      "unitPrice": 12999.00,
      "discountPercent": 8.46,
      "gstPercent": 18.00
    }
  ]
}
```

**Validation:**
| Field | Rules |
|---|---|
| invoiceDate | Required |
| paymentMode | Required: CASH, CARD, UPI, CREDIT, SPLIT |
| paidAmount | Required ≥ 0, ≤ grandTotal |
| items | Required, at least 1 item |
| items[].productName | Required |
| items[].quantity | Required, > 0 |
| items[].unitPrice | Required, ≥ 0 |
| items[].gstPercent | Required if gstInvoice=true |

**Business logic:**
- Invoice number auto-generated from shop prefix + counter (e.g., `INV-00042`)
- Stock is reduced for each product item (using internal `InventoryService.reduceStock`)
- If `customerId` provided, outstanding balance is updated on customer ledger
- `status` = `PAID` if paidAmount ≥ grandTotal, `PARTIALLY_PAID` if 0 < paidAmount < grandTotal, `ISSUED` if paidAmount = 0
- **GST split:** if `placeOfSupply` differs from the shop's own `state` (set in Shop profile), the full GST amount is charged as `igst`. Otherwise it's split equally into `cgst` + `sgst`. If `placeOfSupply` is omitted, the customer's saved `state` is used (when `customerId` is linked); if neither is available, it defaults to intra-state (CGST+SGST).

**Response `201`:** Full invoice object (see GET invoice).

---

### GET `/v1/billing/invoices/{invoiceId}`
Get a single invoice with all line items.

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "invoiceNumber": "INV-00042",
    "customerId": "uuid",
    "customerName": "Suresh Patel",
    "customerMobile": "9988776655",
    "customerGst": null,
    "invoiceDate": "2026-06-30",
    "dueDate": "2026-07-15",
    "subtotal": 10000.00,
    "discountAmount": 0.00,
    "taxableAmount": 10000.00,
    "cgst": 900.00,
    "sgst": 900.00,
    "igst": 0.00,
    "totalGst": 1800.00,
    "grandTotal": 11800.00,
    "paidAmount": 6800.00,
    "balanceAmount": 5000.00,
    "paymentMode": "SPLIT",
    "status": "PARTIALLY_PAID",
    "gstInvoice": true,
    "notes": "Thank you!",
    "items": [
      {
        "id": "uuid",
        "productId": "uuid",
        "productName": "Samsung Galaxy M14",
        "unit": "PCS",
        "barcode": "8901234567890",
        "quantity": 1,
        "unitPrice": 12999.00,
        "discountPercent": 0.00,
        "discountAmount": 0.00,
        "taxableAmount": 10000.00,
        "gstPercent": 18.00,
        "cgst": 900.00,
        "sgst": 900.00,
        "igst": 0.00,
        "totalAmount": 11800.00
      }
    ],
    "createdAt": "2026-06-30T10:00:00Z",
    "updatedAt": "2026-06-30T10:00:00Z"
  }
}
```

---

### PATCH `/v1/billing/invoices/{invoiceId}/payment`
Record additional payment on a partially-paid invoice.

**Request Body:**
```json
{ "amount": 5000.00, "paymentMode": "UPI" }
```

**Response `200`:** Updated invoice object.

---

### DELETE `/v1/billing/invoices/{invoiceId}`
Soft-delete an invoice (stock is restored, customer outstanding adjusted).

**Query Params:**
| Param | Type | Description |
|---|---|---|
| reason | String | Required deletion reason |

**Response `200`:**
```json
{ "success": true, "message": "Invoice deleted" }
```

---

### PATCH `/v1/billing/invoices/{invoiceId}/restore`
Restore a soft-deleted invoice.

**Response `200`:**
```json
{ "success": true, "message": "Invoice restored" }
```

---

### PATCH `/v1/billing/invoices/{invoiceId}/cancel`
Cancel an issued invoice (stock restored).

**Response `200`:**
```json
{ "success": true, "message": "Invoice cancelled" }
```

---

### GET `/v1/billing/invoices/{invoiceId}/pdf`
Download invoice as PDF (returns binary stream).

**Response `200`:** `Content-Type: application/pdf`

---

### POST `/v1/billing/invoices/{invoiceId}/whatsapp`
Send invoice PDF to customer via WhatsApp.

**Response `200`:**
```json
{ "success": true, "message": "Invoice sent via WhatsApp" }
```

---

### GET `/v1/billing/estimates`
List estimates/quotations.

**Query Params:** `status`, `customerId`, `startDate`, `endDate`, `keyword`, `page`, `size`  
**Response `200`:** Paginated list of estimate summaries.

---

### POST `/v1/billing/estimates`
Create a new estimate/quotation.

**Request Body:** Same structure as invoice but without `paidAmount` and `paymentMode`.

**Response `201`:** Full estimate object.

---

### GET `/v1/billing/estimates/{estimateId}`
Get estimate with all line items.

**Response `200`:** Full estimate object (same structure as invoice).

---

### PUT `/v1/billing/estimates/{estimateId}`
Update an estimate (allowed while status = DRAFT or SENT).

**Response `200`:** Updated estimate object.

---

### POST `/v1/billing/estimates/{estimateId}/convert`
Convert an accepted estimate to an invoice.

**Request Body:**
```json
{ "paidAmount": 5000.00, "paymentMode": "CASH", "invoiceDate": "2026-06-30" }
```

**Response `201`:** The newly created invoice object.

---

### DELETE `/v1/billing/estimates/{estimateId}`
Delete an estimate.

**Response `200`:**
```json
{ "success": true, "message": "Estimate deleted" }
```

---

## 8. Purchase

Base path: `/v1/purchase`  
**Auth:** Required | **Role:** SHOP_OWNER  
**Note:** All write operations require an active subscription. Creating a purchase auto-updates stock.

---

### GET `/v1/purchase/suppliers`
List all suppliers.

**Query Params:** `keyword` (search by name/mobile), `page`, `size`  
**Response `200`:**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": "uuid",
        "name": "Raj Distributors",
        "contactPerson": "Rajan Shah",
        "mobile": "9876543210",
        "email": "raj@dist.com",
        "gstNumber": "27AAPFU0939F1ZV",
        "outstandingPayable": 25000.00,
        "active": true,
        "createdAt": "..."
      }
    ],
    "page": 0, "size": 20, "totalElements": 15, "totalPages": 1, "first": true, "last": true
  }
}
```

---

### POST `/v1/purchase/suppliers`
Add a new supplier.

**Request Body:**
```json
{
  "name": "Raj Distributors",
  "contactPerson": "Rajan Shah",
  "mobile": "9876543210",
  "email": "raj@dist.com",
  "address": "Mumbai, MH",
  "gstNumber": "27AAPFU0939F1ZV"
}
```

**Validation:**
| Field | Rules |
|---|---|
| name | Required, 2–150 chars |
| mobile | Optional, valid Indian mobile, unique within shop |
| gstNumber | Optional, valid GST format |

**Response `201`:** Supplier object.

---

### GET `/v1/purchase/suppliers/{supplierId}`
Get supplier details.

**Response `200`:** Full supplier object.

---

### PUT `/v1/purchase/suppliers/{supplierId}`
Update supplier.

**Response `200`:** Updated supplier object.

---

### DELETE `/v1/purchase/suppliers/{supplierId}`
Soft-delete a supplier.

**Response `200`:**
```json
{ "success": true, "message": "Supplier deleted" }
```

---

### GET `/v1/purchase`
List purchase entries.

**Query Params:**
| Param | Type | Default | Description |
|---|---|---|---|
| supplierId | UUID | — | Filter by supplier |
| startDate | String | — | `yyyy-MM-dd` |
| endDate | String | — | `yyyy-MM-dd` |
| page | int | 0 | Page number |
| size | int | 20 | Max 100 |

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": "uuid",
        "purchaseNumber": "PUR-00012",
        "supplierName": "Raj Distributors",
        "purchaseDate": "2026-06-15",
        "grandTotal": 52000.00,
        "paidAmount": 52000.00,
        "balanceAmount": 0.00,
        "status": "CONFIRMED",
        "itemCount": 8,
        "createdAt": "..."
      }
    ],
    "page": 0, "size": 20, "totalElements": 12, "totalPages": 1, "first": true, "last": true
  }
}
```

---

### POST `/v1/purchase`
Create a new purchase entry. Stock is automatically increased for each item.

**Request Body:**
```json
{
  "supplierId": "uuid-or-null",
  "supplierName": "Raj Distributors",
  "supplierMobile": "9876543210",
  "purchaseDate": "2026-06-15",
  "paymentMode": "CASH",
  "paidAmount": 52000.00,
  "notes": "Monthly stock replenishment",
  "items": [
    {
      "productId": "uuid",
      "productName": "Samsung Galaxy M14",
      "unit": "PCS",
      "quantity": 10,
      "unitPrice": 10500.00,
      "gstPercent": 18.00
    }
  ]
}
```

**Response `201`:** Full purchase object.

---

### GET `/v1/purchase/{purchaseId}`
Get a single purchase with all line items.

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "id": "uuid",
    "purchaseNumber": "PUR-00012",
    "supplierId": "uuid",
    "supplierName": "Raj Distributors",
    "purchaseDate": "2026-06-15",
    "subtotal": 44068.00,
    "totalGst": 7932.00,
    "grandTotal": 52000.00,
    "paidAmount": 52000.00,
    "balanceAmount": 0.00,
    "paymentMode": "CASH",
    "status": "CONFIRMED",
    "notes": "Monthly stock",
    "items": [
      {
        "id": "uuid",
        "productId": "uuid",
        "productName": "Samsung Galaxy M14",
        "unit": "PCS",
        "quantity": 10,
        "unitPrice": 10500.00,
        "gstPercent": 18.00,
        "gstAmount": 7932.00,
        "totalAmount": 52000.00
      }
    ],
    "createdAt": "..."
  }
}
```

---

### DELETE `/v1/purchase/{purchaseId}`
Delete a purchase (stock is reversed).

**Query Params:** `reason` (Required)  
**Response `200`:**
```json
{ "success": true, "message": "Purchase deleted and stock reversed" }
```

---

### POST `/v1/purchase/{purchaseId}/returns`
Return specific purchased items to the supplier (partial or full). Stock is reduced by the returned quantity and the supplier's outstanding payable is decreased by the return amount.

**Request Body:**
```json
{
  "returnDate": "2026-07-30",
  "reason": "5 units had a stitching defect",
  "items": [
    { "purchaseItemId": "uuid-of-line-item-in-the-purchase", "quantity": 5 }
  ]
}
```

**Validation:**
- `items[].quantity` cannot exceed (purchased quantity − already returned quantity) for that line item; returns `409` with `errorCode: RETURN_QUANTITY_EXCEEDS_PURCHASED` otherwise.

**Response `201`:**
```json
{
  "success": true,
  "message": "Purchase return recorded",
  "data": {
    "id": "uuid",
    "returnNumber": "RET-00001",
    "purchaseId": "uuid",
    "purchaseNumber": "PUR-00012",
    "supplierId": "uuid",
    "supplierName": "Raj Distributors",
    "returnDate": "2026-07-30",
    "reason": "5 units had a stitching defect",
    "subtotal": 1250.00,
    "totalGst": 150.00,
    "grandTotal": 1400.00,
    "itemCount": 1,
    "items": [
      {
        "id": "uuid",
        "purchaseItemId": "uuid",
        "productId": "uuid",
        "productName": "Cotton Shirt",
        "unit": "PCS",
        "quantity": 5,
        "unitPrice": 250.00,
        "gstPercent": 12.00,
        "gstAmount": 150.00,
        "totalAmount": 1400.00
      }
    ],
    "createdAt": "..."
  }
}
```

---

### GET `/v1/purchase/returns`
List purchase returns.

**Query Params:** `page`, `size`  
**Response `200`:** Paginated list of return objects (same shape as above).

---

### GET `/v1/purchase/returns/{returnId}`
Get a single purchase return with line items.

**Response `200`:** Full return object.

---

## 9. Expense

Base path: `/v1/expenses`  
**Auth:** Required | **Role:** SHOP_OWNER

---

### GET `/v1/expenses/categories`
List all expense categories.

**Response `200`:**
```json
{
  "success": true,
  "data": [
    { "id": "uuid", "name": "Rent", "icon": "🏠", "active": true },
    { "id": "uuid", "name": "Electricity", "icon": "💡", "active": true },
    { "id": "uuid", "name": "Salaries", "icon": "👨‍💼", "active": true }
  ]
}
```

---

### POST `/v1/expenses/categories`
Create an expense category.

**Request Body:**
```json
{ "name": "Rent", "icon": "🏠" }
```

**Response `201`:** Category object.

---

### PUT `/v1/expenses/categories/{categoryId}`
Update an expense category.

**Response `200`:** Updated category object.

---

### DELETE `/v1/expenses/categories/{categoryId}`
Delete an expense category.

**Response `200`:**
```json
{ "success": true, "message": "Category deleted" }
```

---

### GET `/v1/expenses`
List expenses with filters.

**Query Params:**
| Param | Type | Default | Description |
|---|---|---|---|
| categoryId | UUID | — | Filter by category |
| startDate | String | — | `yyyy-MM-dd` |
| endDate | String | — | `yyyy-MM-dd` |
| paymentMode | String | — | CASH / UPI / BANK_TRANSFER / CARD |
| page | int | 0 | Page number |
| size | int | 20 | Max 100 |
| sortBy | String | `expenseDate` | Sort field |
| sortDir | String | `desc` | `asc` / `desc` |

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "id": "uuid",
        "categoryId": "uuid",
        "categoryName": "Rent",
        "description": "June 2026 shop rent",
        "amount": 15000.00,
        "paymentMode": "BANK_TRANSFER",
        "expenseDate": "2026-06-01",
        "receiptUrl": "/uploads/receipts/uuid.jpg",
        "notes": null,
        "createdAt": "..."
      }
    ],
    "page": 0, "size": 20, "totalElements": 24, "totalPages": 2, "first": true, "last": false
  }
}
```

---

### POST `/v1/expenses`
Add a new expense.

**Request Body:**
```json
{
  "categoryId": "uuid",
  "description": "June 2026 shop rent",
  "amount": 15000.00,
  "paymentMode": "BANK_TRANSFER",
  "expenseDate": "2026-06-01",
  "notes": "Paid to landlord via NEFT"
}
```

**Validation:**
| Field | Rules |
|---|---|
| categoryId | Required, must exist |
| description | Required, max 500 chars |
| amount | Required, > 0 |
| paymentMode | Required: CASH, UPI, CARD, BANK_TRANSFER, CHEQUE |
| expenseDate | Required, not future |

**Response `201`:** Expense object.

---

### GET `/v1/expenses/{expenseId}`
Get a single expense.

**Response `200`:** Expense object.

---

### PUT `/v1/expenses/{expenseId}`
Update an expense.

**Response `200`:** Updated expense object.

---

### DELETE `/v1/expenses/{expenseId}`
Delete an expense.

**Response `200`:**
```json
{ "success": true, "message": "Expense deleted" }
```

---

### POST `/v1/expenses/{expenseId}/receipt`
Upload a receipt image for an expense.

**Content-Type:** `multipart/form-data`  
**Form Params:** `file` (JPEG/PNG/WebP, max 2MB)  
**Response `200`:**
```json
{ "success": true, "message": "Receipt uploaded", "data": "/uploads/receipts/uuid_ts.jpg" }
```

---

## 10. Dashboard

Base path: `/v1/dashboard`  
**Auth:** Required | **Role:** SHOP_OWNER

---

### GET `/v1/dashboard`
Full dashboard — today summary, current-month summary, outstanding balances, and recent activity.

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "today": {
      "totalSales": 25600.00,
      "invoiceCount": 8,
      "totalPurchases": 0.00,
      "purchaseCount": 0,
      "totalExpenses": 500.00,
      "expenseCount": 2,
      "netRevenue": 25100.00
    },
    "currentMonth": {
      "totalSales": 385000.00,
      "invoiceCount": 142,
      "totalPurchases": 210000.00,
      "purchaseCount": 38,
      "totalExpenses": 45000.00,
      "expenseCount": 22,
      "netRevenue": 130000.00
    },
    "outstandings": {
      "totalCustomerOutstanding": 85000.00,
      "customersWithOutstanding": 23,
      "totalSupplierOutstanding": 42000.00,
      "suppliersWithOutstanding": 7
    },
    "recentActivity": {
      "recentInvoices": [ "...5 InvoiceSummaryResponse objects..." ],
      "lowStockProducts": [ "...up to 10 ProductResponse objects where stock ≤ lowStockAlert..." ]
    }
  }
}

---

## 11. Reports

Base path: `/v1/reports`  
**Auth:** Required | **Role:** SHOP_OWNER

---

### GET `/v1/reports/sales`
Sales summary for a date range with per-day breakdown.

**Query Params:**
| Param | Type | Required | Description |
|---|---|---|---|
| startDate | String | Yes | `yyyy-MM-dd` |
| endDate | String | Yes | `yyyy-MM-dd` |

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "startDate": "2026-06-01",
    "endDate": "2026-06-30",
    "totalSales": 385000.00,
    "invoiceCount": 142,
    "totalDiscount": 12000.00,
    "totalGst": 58861.02,
    "totalCollected": 300000.00,
    "totalOutstanding": 85000.00,
    "dailyBreakdown": [
      { "date": "2026-06-30", "amount": 25600.00, "count": 8 },
      { "date": "2026-06-29", "amount": 18900.00, "count": 6 }
    ]
  }
}
```

---

### GET `/v1/reports/purchases`
Purchase summary for a date range.

**Query Params:** `startDate` (required), `endDate` (required)  
**Response `200`:**
```json
{
  "success": true,
  "data": {
    "startDate": "2026-06-01",
    "endDate": "2026-06-30",
    "totalPurchases": 210000.00,
    "purchaseCount": 38,
    "totalGst": 22000.00,
    "totalPaid": 168000.00,
    "totalOutstanding": 42000.00
  }
}
```

---

### GET `/v1/reports/expenses`
Expense summary with per-category breakdown.

**Query Params:** `startDate` (required), `endDate` (required)  
**Response `200`:**
```json
{
  "success": true,
  "data": {
    "startDate": "2026-06-01",
    "endDate": "2026-06-30",
    "totalExpenses": 45000.00,
    "expenseCount": 22,
    "byCategory": {
      "Rent": 15000.00,
      "Electricity": 3000.00,
      "Staff Salary": 25000.00
    },
    "topCategories": ["Staff Salary", "Rent", "Electricity"]
  }
}
```

---

### GET `/v1/reports/profit-loss`
Profit & Loss statement for a date range.

**Query Params:** `startDate` (required), `endDate` (required)  
**Response `200`:**
```json
{
  "success": true,
  "data": {
    "startDate": "2026-06-01",
    "endDate": "2026-06-30",
    "totalRevenue": 385000.00,
    "totalPurchases": 210000.00,
    "grossProfit": 175000.00,
    "totalExpenses": 45000.00,
    "netProfit": 130000.00,
    "netProfitMarginPercent": 33.77
  }
}
```

---

### GET `/v1/reports/stock`
Current inventory stock report — low stock items, out-of-stock count, and total stock value.

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "totalProducts": 320,
    "lowStockCount": 8,
    "outOfStockCount": 2,
    "totalStockValue": 1850000.00,
    "lowStockItems": [
      {
        "productName": "Samsung Galaxy M14",
        "sku": "MOB-SAM-M14",
        "currentStock": 2.000,
        "lowStockAlert": 5.000,
        "sellingPrice": 12999.00
      }
    ]
  }
}
```

---

### GET `/v1/reports/gst`
GST report for a date range — CGST/SGST/IGST collected on sales, GST vs non-GST invoice split, and net GST payable after offsetting input GST paid on purchases. Useful for GSTR filing prep.

**Query Params:** `startDate` (required), `endDate` (required)  
**Response `200`:**
```json
{
  "success": true,
  "data": {
    "startDate": "2026-07-01",
    "endDate": "2026-07-31",
    "gstInvoiceCount": 2,
    "nonGstInvoiceCount": 0,
    "taxableAmount": 1000.00,
    "cgst": 30.00,
    "sgst": 30.00,
    "igst": 60.00,
    "outputGst": 120.00,
    "inputGst": 600.00,
    "netGstPayable": 0.00
  }
}
```
`outputGst` = GST collected on sales (cgst+sgst+igst). `inputGst` = GST paid on purchases in the same range (input tax credit). `netGstPayable` = `outputGst - inputGst`, floored at 0.

---

### GET `/v1/reports/deleted-bills`
List of soft-deleted invoices in a date range (filtered by deletion date), with total amount and reasons.

**Query Params:** `startDate` (required), `endDate` (required)  
**Response `200`:**
```json
{
  "success": true,
  "data": {
    "startDate": "2026-07-01",
    "endDate": "2026-07-31",
    "deletedCount": 1,
    "totalAmount": 560.00,
    "bills": [
      {
        "invoiceNumber": "INV-00002",
        "customerName": "Delhi Customer",
        "grandTotal": 560.00,
        "deletionReason": "Customer cancelled order",
        "deletedAt": "2026-07-30T12:26:23.629"
      }
    ]
  }
}
```

---

## 12. Admin

Base path: `/v1/admin`  
**Auth:** Required | **Role:** ADMIN only

---

### GET `/v1/admin/dashboard`
Platform-wide metrics: total users, shops, subscription counts, and subscription revenue.

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "totalUsers": 1250,
    "totalShops": 1250,
    "activeSubscriptions": 980,
    "trialSubscriptions": 120,
    "expiredSubscriptions": 150,
    "totalRevenue": 97020.00,
    "totalInvoicesAllShops": 185400
  }
}
```

---

### GET `/v1/admin/shops`
List all shops with optional keyword search (by shop name or owner name).

**Query Params:**
| Param | Type | Default | Description |
|---|---|---|---|
| keyword | String | — | Searches shopName and ownerName |
| page | int | 0 | Page number |
| size | int | 20 | Max 50 |

**Response `200`:**
```json
{
  "success": true,
  "data": {
    "content": [
      {
        "shopId": "uuid",
        "shopName": "Ramesh Garment Store",
        "ownerName": "Ramesh Kumar",
        "mobile": "9876543210",
        "email": "ramesh@shop.com",
        "city": "Mumbai",
        "subscriptionStatus": "ACTIVE",
        "subscriptionPlan": "Business",
        "createdAt": "2026-01-15T08:00:00Z"
      }
    ],
    "page": 0, "size": 20, "totalElements": 1250, "totalPages": 63, "first": true, "last": false
  }
}
```

---

### GET `/v1/admin/shops/{shopId}`
Get full details of a specific shop including subscription status.

**Response `200`:** Single `ShopAdminResponse` object (same shape as list item).

---

### PUT `/v1/admin/shops/{shopId}/subscription`
Override a shop's subscription plan and end date (admin manual activation/extension).

**Request Body:**
```json
{
  "planId": "uuid",
  "newEndDate": "2027-06-30",
  "reason": "Complimentary extension for beta user"
}
```

**Validation:** `planId` required; `newEndDate` must be present or future; `reason` required.  
**Response `200`:** `{ "success": true, "message": "Subscription updated" }`

---

### POST `/v1/admin/shops/{shopId}/deactivate`
Suspend a shop by setting its subscription status to `SUSPENDED`.

**Query Params:** `reason` (String, required)  
**Response `200`:** `{ "success": true, "message": "Shop deactivated" }`

---

## Error Responses

All errors follow the same structure:

```json
{
  "success": false,
  "message": "Human-readable error message",
  "errorCode": "MACHINE_READABLE_CODE",
  "timestamp": "2026-06-30T10:00:00Z"
}
```

**Validation errors (422):**
```json
{
  "success": false,
  "message": "Validation failed",
  "errorCode": "VALIDATION_ERROR",
  "data": {
    "mobile": "Invalid Indian mobile number",
    "password": "Password must contain at least one uppercase..."
  }
}
```

| HTTP Status | errorCode | Meaning |
|---|---|---|
| 400 | `BUSINESS_ERROR` | Business rule violation |
| 400 | `OTP_EXPIRED` | OTP has expired |
| 400 | `OTP_MISMATCH` | Wrong OTP entered |
| 401 | `UNAUTHORIZED` | No token or invalid token |
| 401 | `INVALID_CREDENTIALS` | Wrong username/password |
| 401 | `INVALID_REFRESH_TOKEN` | Refresh token invalid/expired |
| 402 | `SUBSCRIPTION_EXPIRED` | Subscription has lapsed |
| 403 | `FORBIDDEN` | Role not permitted |
| 404 | `RESOURCE_NOT_FOUND` | Entity not found |
| 409 | `DUPLICATE_RESOURCE` | Already exists (username/mobile/email) |
| 422 | `VALIDATION_ERROR` | Request body validation failed |
| 500 | `INTERNAL_ERROR` | Unexpected server error |
