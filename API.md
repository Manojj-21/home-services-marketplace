# API Documentation

Base URL: `http://localhost:8080/api`

## Bookings

### Create Booking
**POST** `/bookings`

Creates a new booking and auto-assigns an available provider if possible.

**Request Body:**
```json
{
  "customerName": "John Doe",
  "serviceType": "Plumbing",
  "address": "123 Main Street"
}
```

**Response:** `200 OK`
```json
{
  "id": 1,
  "customerName": "John Doe",
  "serviceType": "Plumbing",
  "address": "123 Main Street",
  "status": "ASSIGNED",
  "providerId": 1,
  "providerName": "John's Plumbing",
  "createdAt": "2024-01-15T10:30:00",
  "updatedAt": "2024-01-15T10:30:00",
  "notes": null
}
```

---

### Get All Bookings
**GET** `/bookings`

Returns all bookings in the system.

**Response:** `200 OK`
```json
[
  {
    "id": 1,
    "customerName": "John Doe",
    "serviceType": "Plumbing",
    "status": "ASSIGNED",
    ...
  }
]
```

---

### Get Booking by ID
**GET** `/bookings/{id}`

Returns a specific booking.

**Response:** `200 OK`
```json
{
  "id": 1,
  "customerName": "John Doe",
  ...
}
```

---

### Assign Provider
**POST** `/bookings/{id}/assign`

Manually assigns a provider to a booking.

**Request Body:**
```json
{
  "providerId": 2
}
```

**Response:** `200 OK` - Updated booking object

---

### Update Booking Status
**POST** `/bookings/{id}/status`

Updates the booking status following state machine rules.

**Request Body:**
```json
{
  "status": "IN_PROGRESS",
  "actor": "PROVIDER",
  "reason": "Started work on site"
}
```

**Valid Status Values:**
- `PENDING`
- `ASSIGNED`
- `IN_PROGRESS`
- `COMPLETED`
- `CANCELLED`
- `REJECTED`

**Valid Actor Values:**
- `SYSTEM`
- `CUSTOMER`
- `PROVIDER`
- `ADMIN`

**Response:** `200 OK` - Updated booking object

**Error:** `500 Internal Server Error` if invalid state transition

---

### Cancel Booking
**POST** `/bookings/{id}/cancel`

Cancels a booking (customer or admin action).

**Request Body:**
```json
{
  "actor": "CUSTOMER",
  "reason": "No longer needed"
}
```

**Response:** `200 OK` - Updated booking object

---

### Reject Booking
**POST** `/bookings/{id}/reject`

Provider rejects a booking. System attempts automatic reassignment.

**Request Body:**
```json
{
  "actor": "PROVIDER",
  "reason": "Fully booked for the day"
}
```

**Response:** `200 OK` - Updated booking object

---

### Admin Override
**POST** `/bookings/{id}/override`

Admin can force any status change, bypassing state machine rules.

**Request Body:**
```json
{
  "status": "COMPLETED",
  "reason": "Manual completion after phone confirmation"
}
```

**Response:** `200 OK` - Updated booking object

---

### Get Booking History
**GET** `/bookings/{id}/history`

Returns complete audit trail for a booking.

**Response:** `200 OK`
```json
[
  {
    "id": 1,
    "bookingId": 1,
    "fromStatus": null,
    "toStatus": "PENDING",
    "actor": "SYSTEM",
    "reason": "Booking created",
    "timestamp": "2024-01-15T10:30:00"
  },
  {
    "id": 2,
    "bookingId": 1,
    "fromStatus": "PENDING",
    "toStatus": "ASSIGNED",
    "actor": "SYSTEM",
    "reason": "Provider assigned",
    "timestamp": "2024-01-15T10:30:01"
  }
]
```

---

## Providers

### Get All Providers
**GET** `/providers`

Returns all service providers.

**Response:** `200 OK`
```json
[
  {
    "id": 1,
    "name": "John's Plumbing",
    "serviceType": "Plumbing",
    "available": true
  }
]
```

---

### Get Provider Bookings
**GET** `/providers/{id}/bookings`

Returns all bookings assigned to a specific provider.

**Response:** `200 OK`
```json
[
  {
    "id": 1,
    "customerName": "John Doe",
    "serviceType": "Plumbing",
    "status": "ASSIGNED",
    "providerId": 1,
    ...
  }
]
```

---

### Create Provider
**POST** `/providers`

Creates a new service provider.

**Request Body:**
```json
{
  "name": "Quick Fix Plumbing",
  "serviceType": "Plumbing",
  "available": true
}
```

**Response:** `200 OK` - Created provider object

---

## State Machine Rules

### Valid Transitions

| From State   | To State     | Allowed |
|--------------|--------------|---------|
| PENDING      | ASSIGNED     | ✓       |
| PENDING      | CANCELLED    | ✓       |
| ASSIGNED     | IN_PROGRESS  | ✓       |
| ASSIGNED     | CANCELLED    | ✓       |
| ASSIGNED     | REJECTED     | ✓       |
| IN_PROGRESS  | COMPLETED    | ✓       |
| IN_PROGRESS  | CANCELLED    | ✓       |
| COMPLETED    | *            | ✗       |
| CANCELLED    | *            | ✗       |
| REJECTED     | *            | ✗       |

**Note:** Admin override bypasses these rules.

---

## Error Responses

### 404 Not Found
```json
{
  "timestamp": "2024-01-15T10:30:00",
  "status": 404,
  "error": "Not Found",
  "message": "No value present",
  "path": "/api/bookings/999"
}
```

### 500 Internal Server Error
```json
{
  "timestamp": "2024-01-15T10:30:00",
  "status": 500,
  "error": "Internal Server Error",
  "message": "Invalid status transition from COMPLETED to PENDING",
  "path": "/api/bookings/1/status"
}
```

---

## Example Workflows

### Complete Booking Flow
```bash
# 1. Create booking
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Alice","serviceType":"Plumbing","address":"123 St"}'

# 2. Start service
curl -X POST http://localhost:8080/api/bookings/1/status \
  -H "Content-Type: application/json" \
  -d '{"status":"IN_PROGRESS","actor":"PROVIDER","reason":"On site"}'

# 3. Complete service
curl -X POST http://localhost:8080/api/bookings/1/status \
  -H "Content-Type: application/json" \
  -d '{"status":"COMPLETED","actor":"PROVIDER","reason":"Work finished"}'

# 4. View history
curl http://localhost:8080/api/bookings/1/history
```

### Rejection and Retry Flow
```bash
# 1. Create booking
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Bob","serviceType":"Electrical","address":"456 Ave"}'

# 2. Provider rejects (auto-retry happens)
curl -X POST http://localhost:8080/api/bookings/1/reject \
  -H "Content-Type: application/json" \
  -d '{"actor":"PROVIDER","reason":"Unavailable"}'

# 3. Check if reassigned
curl http://localhost:8080/api/bookings/1
```

### Admin Intervention
```bash
# Force complete a stuck booking
curl -X POST http://localhost:8080/api/bookings/1/override \
  -H "Content-Type: application/json" \
  -d '{"status":"COMPLETED","reason":"Customer confirmed completion via phone"}'
```
