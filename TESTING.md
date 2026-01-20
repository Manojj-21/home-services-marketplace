# Test Scenarios & Validation Guide

## Overview
This document provides comprehensive test scenarios to validate all features of the Home Services Marketplace system.

---

## Pre-Test Setup

1. Start the application: `mvn spring-boot:run`
2. Access: http://localhost:8080
3. Verify 3 providers are pre-loaded:
   - John's Plumbing (ID: 1)
   - Elite Electricians (ID: 2)
   - Clean Sweep (ID: 3)

---

## Test Suite 1: Happy Path Scenarios

### Test 1.1: Complete Booking Lifecycle
**Objective**: Verify end-to-end booking flow

**Steps**:
1. Navigate to http://localhost:8080/bookings/new
2. Enter:
   - Customer Name: "Alice Johnson"
   - Service Type: "Plumbing"
   - Address: "123 Oak Street"
3. Click "Create Booking"
4. **Verify**: Redirected to booking detail page
5. **Verify**: Status shows "ASSIGNED"
6. **Verify**: Provider shows "John's Plumbing"
7. Click "Start Service"
8. **Verify**: Status changes to "IN_PROGRESS"
9. Click "Mark Complete"
10. **Verify**: Status changes to "COMPLETED"
11. **Verify**: No action buttons visible (terminal state)

**Expected Result**: ✅ Booking completes successfully through all states

---

### Test 1.2: Auto-Assignment
**Objective**: Verify automatic provider assignment

**Steps**:
1. Create booking via API:
```bash
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Bob Smith","serviceType":"Electrical","address":"456 Pine Ave"}'
```
2. **Verify Response**: 
   - `status`: "ASSIGNED"
   - `providerId`: 2
   - `providerName`: "Elite Electricians"

**Expected Result**: ✅ Provider automatically assigned based on service type

---

### Test 1.3: Booking History Tracking
**Objective**: Verify complete audit trail

**Steps**:
1. Create a booking (any service type)
2. Update status to IN_PROGRESS
3. Update status to COMPLETED
4. Navigate to booking detail page
5. Scroll to "Booking History" section
6. **Verify**: At least 3 events logged:
   - PENDING creation
   - ASSIGNED (auto-assignment)
   - IN_PROGRESS transition
   - COMPLETED transition
7. **Verify**: Each event has timestamp, actor, and reason

**Expected Result**: ✅ Complete audit trail with all state changes

---

## Test Suite 2: Failure Handling

### Test 2.1: Customer Cancellation (Early Stage)
**Objective**: Verify customer can cancel before service starts

**Steps**:
1. Create a new booking
2. On booking detail page, click "Cancel Booking"
3. Enter reason: "Changed my mind"
4. **Verify**: Status changes to "CANCELLED"
5. **Verify**: No action buttons visible
6. Check booking history
7. **Verify**: Cancellation event logged with actor "CUSTOMER"

**Expected Result**: ✅ Booking cancelled successfully

---

### Test 2.2: Customer Cancellation (During Service)
**Objective**: Verify cancellation during IN_PROGRESS state

**Steps**:
1. Create booking and move to IN_PROGRESS
2. Click "Cancel Booking"
3. Enter reason: "Emergency - need to reschedule"
4. **Verify**: Status changes to "CANCELLED"
5. **Verify**: Event logged with reason

**Expected Result**: ✅ Can cancel even during service

---

### Test 2.3: Provider Rejection
**Objective**: Verify provider can reject assigned bookings

**Steps**:
1. Create booking for "Plumbing" (assigns to John's Plumbing)
2. Navigate to http://localhost:8080/providers/1
3. Find the booking in the list
4. Click "Reject"
5. Enter reason: "Fully booked today"
6. **Verify**: Booking disappears from provider's list
7. Go back to booking detail
8. **Verify**: Status is "REJECTED" or "PENDING" (if reassigned)

**Expected Result**: ✅ Provider successfully rejects booking

---

### Test 2.4: Automatic Retry on Rejection
**Objective**: Verify system attempts reassignment after rejection

**Setup**: Need multiple providers for same service type
1. Create a second plumbing provider via API:
```bash
curl -X POST http://localhost:8080/api/providers \
  -H "Content-Type: application/json" \
  -d '{"name":"Quick Fix Plumbing","serviceType":"Plumbing","available":true}'
```

**Steps**:
1. Create booking for "Plumbing"
2. Note which provider is assigned (e.g., Provider 1)
3. Reject the booking as Provider 1
4. **Verify**: System automatically assigns to Provider 4 (Quick Fix)
5. Check booking history
6. **Verify**: Shows rejection event followed by new assignment

**Expected Result**: ✅ Automatic reassignment on rejection

---

### Test 2.5: No Provider Available
**Objective**: Verify graceful handling when no providers available

**Steps**:
1. Create booking for "Carpentry" (no provider for this service)
2. **Verify**: Booking created with status "PENDING"
3. **Verify**: Provider field shows "Not assigned"
4. **Verify**: No errors thrown

**Expected Result**: ✅ Graceful handling of unavailable service

---

## Test Suite 3: Admin Operations

### Test 3.1: Manual Provider Assignment
**Objective**: Verify admin can manually assign providers

**Steps**:
1. Create booking for "Carpentry" (stays PENDING)
2. Navigate to http://localhost:8080/admin
3. Find the booking in the list
4. Click "Assign"
5. Enter provider ID: 1 (John's Plumbing)
6. **Verify**: Booking status changes to "ASSIGNED"
7. **Verify**: Provider name updated
8. Check booking history
9. **Verify**: Assignment logged with actor "ADMIN"

**Expected Result**: ✅ Admin successfully assigns provider

---

### Test 3.2: Admin Status Override
**Objective**: Verify admin can force any status change

**Steps**:
1. Create booking and move to COMPLETED
2. Navigate to admin panel
3. Click "Override" on the completed booking
4. Enter status: "IN_PROGRESS"
5. Enter reason: "Customer reported incomplete work"
6. **Verify**: Status changes from COMPLETED to IN_PROGRESS
7. **Verify**: Override logged with actor "ADMIN"

**Expected Result**: ✅ Admin bypasses state machine rules

---

### Test 3.3: Admin Override Invalid Transition
**Objective**: Verify admin can make normally invalid transitions

**Steps**:
1. Create booking in PENDING state
2. Use admin override to jump directly to COMPLETED
3. Enter reason: "Service completed offline"
4. **Verify**: Status changes directly to COMPLETED
5. **Verify**: No intermediate states required

**Expected Result**: ✅ Admin override bypasses validation

---

## Test Suite 4: Provider Workflow

### Test 4.1: Provider Dashboard View
**Objective**: Verify provider can see assigned bookings

**Steps**:
1. Create 3 bookings for "Plumbing"
2. Navigate to http://localhost:8080/providers/1
3. **Verify**: Provider name displayed
4. **Verify**: All 3 bookings visible in table
5. **Verify**: Each booking shows customer, service, address, status
6. **Verify**: Action buttons available for ASSIGNED bookings

**Expected Result**: ✅ Provider sees all assigned work

---

### Test 4.2: Provider Accept Booking
**Objective**: Verify provider can start service

**Steps**:
1. Create booking for "Electrical"
2. Navigate to http://localhost:8080/providers/2
3. Click "View" on the assigned booking
4. Click "Start Service"
5. **Verify**: Status changes to "IN_PROGRESS"
6. **Verify**: "Mark Complete" button appears
7. **Verify**: Event logged with actor "PROVIDER"

**Expected Result**: ✅ Provider successfully starts service

---

### Test 4.3: Provider Complete Service
**Objective**: Verify provider can mark service complete

**Steps**:
1. Create booking and move to IN_PROGRESS
2. From booking detail page, click "Mark Complete"
3. **Verify**: Status changes to "COMPLETED"
4. **Verify**: All action buttons disappear
5. **Verify**: Completion logged in history

**Expected Result**: ✅ Provider successfully completes service

---

## Test Suite 5: Edge Cases

### Test 5.1: Rapid Status Changes
**Objective**: Verify system handles quick successive updates

**Steps**:
1. Create booking via API
2. Immediately send multiple status update requests:
```bash
curl -X POST http://localhost:8080/api/bookings/1/status \
  -H "Content-Type: application/json" \
  -d '{"status":"IN_PROGRESS","actor":"PROVIDER","reason":"Test"}'

curl -X POST http://localhost:8080/api/bookings/1/status \
  -H "Content-Type: application/json" \
  -d '{"status":"COMPLETED","actor":"PROVIDER","reason":"Test"}'
```
3. **Verify**: All transitions logged correctly
4. **Verify**: Final status is COMPLETED

**Expected Result**: ✅ No race conditions or lost updates

---

### Test 5.2: Invalid State Transition
**Objective**: Verify system rejects invalid transitions

**Steps**:
1. Create booking (status: PENDING)
2. Try to update directly to COMPLETED via API:
```bash
curl -X POST http://localhost:8080/api/bookings/1/status \
  -H "Content-Type: application/json" \
  -d '{"status":"COMPLETED","actor":"PROVIDER","reason":"Test"}'
```
3. **Verify**: Request fails with error
4. **Verify**: Status remains PENDING
5. **Verify**: Error message indicates invalid transition

**Expected Result**: ✅ Invalid transitions rejected

---

### Test 5.3: Cancel Completed Booking
**Objective**: Verify terminal states cannot be changed

**Steps**:
1. Create booking and complete it
2. Try to cancel via API:
```bash
curl -X POST http://localhost:8080/api/bookings/1/cancel \
  -H "Content-Type: application/json" \
  -d '{"reason":"Test","actor":"CUSTOMER"}'
```
3. **Verify**: Request fails
4. **Verify**: Status remains COMPLETED

**Expected Result**: ✅ Terminal states are immutable (except admin override)

---

### Test 5.4: Multiple Rejections
**Objective**: Verify system handles multiple provider rejections

**Setup**: Create 3 providers for same service type

**Steps**:
1. Create booking
2. First provider rejects → reassigns to second
3. Second provider rejects → reassigns to third
4. Third provider rejects → stays REJECTED
5. **Verify**: All rejections logged
6. **Verify**: Final status is REJECTED or PENDING

**Expected Result**: ✅ System exhausts all options before giving up

---

## Test Suite 6: API Validation

### Test 6.1: Create Booking via API
**Objective**: Verify REST API booking creation

```bash
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Test User","serviceType":"Cleaning","address":"789 Elm St"}'
```

**Verify Response**:
- Status code: 200
- Response contains booking ID
- Status is ASSIGNED or PENDING
- Provider assigned if available

**Expected Result**: ✅ API creates booking successfully

---

### Test 6.2: Get All Bookings
**Objective**: Verify list endpoint

```bash
curl http://localhost:8080/api/bookings
```

**Verify Response**:
- Status code: 200
- Returns array of bookings
- Each booking has all required fields

**Expected Result**: ✅ API returns all bookings

---

### Test 6.3: Get Booking History
**Objective**: Verify audit trail endpoint

```bash
curl http://localhost:8080/api/bookings/1/history
```

**Verify Response**:
- Status code: 200
- Returns array of events
- Events ordered by timestamp (newest first)
- Each event has fromStatus, toStatus, actor, reason

**Expected Result**: ✅ API returns complete history

---

## Test Suite 7: UI/UX Validation

### Test 7.1: Responsive Status Display
**Objective**: Verify status badges are color-coded

**Steps**:
1. Create bookings in different states
2. View bookings list page
3. **Verify**: Each status has distinct color:
   - PENDING: Orange
   - ASSIGNED: Blue
   - IN_PROGRESS: Purple
   - COMPLETED: Green
   - CANCELLED: Red
   - REJECTED: Dark Orange

**Expected Result**: ✅ Visual distinction between states

---

### Test 7.2: Navigation Flow
**Objective**: Verify all pages are accessible

**Steps**:
1. Start at home page (redirects to /bookings)
2. Click "Create New Booking" → reaches form
3. Submit form → reaches booking detail
4. Click "Back to Bookings" → returns to list
5. Click "Admin Panel" → reaches admin page
6. Click provider dashboard link → reaches provider view

**Expected Result**: ✅ All navigation works correctly

---

## Test Suite 8: Data Persistence

### Test 8.1: Data Survives Page Refresh
**Objective**: Verify data persists in session

**Steps**:
1. Create a booking
2. Refresh the page (F5)
3. **Verify**: Booking still visible
4. **Verify**: All data intact

**Expected Result**: ✅ Data persists during session

---

### Test 8.2: H2 Console Access
**Objective**: Verify database is accessible

**Steps**:
1. Navigate to http://localhost:8080/h2-console
2. Use connection:
   - JDBC URL: `jdbc:h2:mem:marketplace`
   - Username: `sa`
   - Password: (empty)
3. Click "Connect"
4. Run query: `SELECT * FROM BOOKING`
5. **Verify**: All bookings visible
6. Run query: `SELECT * FROM BOOKING_EVENT`
7. **Verify**: All events logged

**Expected Result**: ✅ Database accessible and populated

---

## Performance Tests

### Test P.1: Bulk Booking Creation
**Objective**: Verify system handles multiple bookings

**Steps**:
1. Create 50 bookings via API (use loop/script)
2. **Verify**: All bookings created successfully
3. **Verify**: Page loads without timeout
4. **Verify**: All bookings visible in list

**Expected Result**: ✅ System handles moderate load

---

## Test Checklist Summary

| Test ID | Test Name | Status | Notes |
|---------|-----------|--------|-------|
| 1.1 | Complete Lifecycle | ⬜ | |
| 1.2 | Auto-Assignment | ⬜ | |
| 1.3 | History Tracking | ⬜ | |
| 2.1 | Customer Cancel (Early) | ⬜ | |
| 2.2 | Customer Cancel (During) | ⬜ | |
| 2.3 | Provider Rejection | ⬜ | |
| 2.4 | Auto Retry | ⬜ | |
| 2.5 | No Provider | ⬜ | |
| 3.1 | Manual Assignment | ⬜ | |
| 3.2 | Admin Override | ⬜ | |
| 3.3 | Invalid Override | ⬜ | |
| 4.1 | Provider Dashboard | ⬜ | |
| 4.2 | Provider Accept | ⬜ | |
| 4.3 | Provider Complete | ⬜ | |
| 5.1 | Rapid Changes | ⬜ | |
| 5.2 | Invalid Transition | ⬜ | |
| 5.3 | Cancel Completed | ⬜ | |
| 5.4 | Multiple Rejections | ⬜ | |
| 6.1 | API Create | ⬜ | |
| 6.2 | API List | ⬜ | |
| 6.3 | API History | ⬜ | |
| 7.1 | Status Colors | ⬜ | |
| 7.2 | Navigation | ⬜ | |
| 8.1 | Data Persistence | ⬜ | |
| 8.2 | H2 Console | ⬜ | |

---

## Automated Test Script (Optional)

Save as `test.sh` (Linux/Mac) or `test.bat` (Windows):

```bash
#!/bin/bash
echo "Running automated tests..."

# Test 1: Create booking
echo "Test 1: Creating booking..."
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Test User","serviceType":"Plumbing","address":"123 Test St"}'

# Test 2: Get all bookings
echo "\nTest 2: Getting all bookings..."
curl http://localhost:8080/api/bookings

# Test 3: Update status
echo "\nTest 3: Updating status..."
curl -X POST http://localhost:8080/api/bookings/1/status \
  -H "Content-Type: application/json" \
  -d '{"status":"IN_PROGRESS","actor":"PROVIDER","reason":"Test"}'

# Test 4: Get history
echo "\nTest 4: Getting history..."
curl http://localhost:8080/api/bookings/1/history

echo "\n\nTests completed!"
```

---

## Bug Reporting Template

If you find issues during testing:

```
**Bug ID**: [Unique identifier]
**Test Case**: [Which test revealed the bug]
**Severity**: [Critical/High/Medium/Low]
**Description**: [What went wrong]
**Steps to Reproduce**:
1. 
2. 
3. 
**Expected Result**: [What should happen]
**Actual Result**: [What actually happened]
**Screenshots**: [If applicable]
```
