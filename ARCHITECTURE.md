# System Architecture & Flow Diagrams

## System Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        Web Browser                          │
│  (Customer UI / Provider Dashboard / Admin Panel)          │
└────────────┬────────────────────────────────┬───────────────┘
             │                                │
             │ HTTP                           │ HTTP
             │                                │
┌────────────▼────────────┐      ┌───────────▼──────────────┐
│   WebController         │      │    ApiController         │
│  (Thymeleaf Views)      │      │   (REST Endpoints)       │
└────────────┬────────────┘      └───────────┬──────────────┘
             │                                │
             └────────────┬───────────────────┘
                          │
                          │ Service Layer
                          │
              ┌───────────▼──────────────┐
              │   BookingService         │
              │  (Business Logic)        │
              │  - State Machine         │
              │  - Auto-Assignment       │
              │  - Retry Logic           │
              │  - Event Logging         │
              └───────────┬──────────────┘
                          │
                          │ Repository Layer
                          │
        ┌─────────────────┼─────────────────┐
        │                 │                 │
┌───────▼────────┐ ┌──────▼──────┐ ┌───────▼────────┐
│ BookingRepo    │ │ ProviderRepo│ │ EventRepo      │
│                │ │             │ │                │
└───────┬────────┘ └──────┬──────┘ └───────┬────────┘
        │                 │                 │
        └─────────────────┼─────────────────┘
                          │
                          │ JPA/Hibernate
                          │
              ┌───────────▼──────────────┐
              │   H2 Database            │
              │  (In-Memory)             │
              │  - bookings              │
              │  - providers             │
              │  - booking_events        │
              └──────────────────────────┘
```

## Booking Lifecycle State Machine

```
                    ┌──────────┐
                    │ PENDING  │
                    └────┬─────┘
                         │
              ┌──────────┼──────────┐
              │                     │
         Auto-Assign           Cancel
              │                     │
              ▼                     ▼
        ┌──────────┐          ┌───────────┐
        │ ASSIGNED │          │ CANCELLED │
        └────┬─────┘          └───────────┘
             │                  (Terminal)
    ┌────────┼────────┐
    │        │        │
  Start   Cancel   Reject
    │        │        │
    ▼        ▼        ▼
┌────────┐ ┌────────┐ ┌─────────┐
│IN_PROG │ │CANCEL  │ │REJECTED │
└───┬────┘ └────────┘ └────┬────┘
    │      (Terminal)       │
    │                       │
Complete              Retry/Reassign
    │                       │
    ▼                       ▼
┌─────────┐           ┌──────────┐
│COMPLETED│           │ PENDING  │
└─────────┘           └──────────┘
(Terminal)
```

## Booking Creation Flow

```
Customer                System              Provider DB
   │                      │                      │
   │  Create Booking      │                      │
   ├─────────────────────►│                      │
   │                      │                      │
   │                      │  Save Booking        │
   │                      │  (Status: PENDING)   │
   │                      ├─────────────────────►│
   │                      │                      │
   │                      │  Query Available     │
   │                      │  Providers           │
   │                      │◄─────────────────────┤
   │                      │                      │
   │                      │  Assign Provider     │
   │                      │  (Status: ASSIGNED)  │
   │                      ├─────────────────────►│
   │                      │                      │
   │                      │  Log Event           │
   │                      ├─────────────────────►│
   │                      │                      │
   │  Return Booking      │                      │
   │◄─────────────────────┤                      │
   │  (with Provider)     │                      │
   │                      │                      │
```

## Provider Rejection & Retry Flow

```
Provider              System              Provider DB
   │                     │                      │
   │  Reject Booking     │                      │
   ├────────────────────►│                      │
   │                     │                      │
   │                     │  Update Status       │
   │                     │  (REJECTED)          │
   │                     ├─────────────────────►│
   │                     │                      │
   │                     │  Log Event           │
   │                     ├─────────────────────►│
   │                     │                      │
   │                     │  Find Alternative    │
   │                     │  Provider            │
   │                     │◄─────────────────────┤
   │                     │                      │
   │                     │  If Found:           │
   │                     │  - Reset to PENDING  │
   │                     │  - Assign New        │
   │                     │  - Update ASSIGNED   │
   │                     ├─────────────────────►│
   │                     │                      │
   │                     │  If Not Found:       │
   │                     │  - Keep REJECTED     │
   │                     │                      │
   │  Return Result      │                      │
   │◄────────────────────┤                      │
   │                     │                      │
```

## Admin Override Flow

```
Admin                 System              Database
  │                     │                      │
  │  Override Status    │                      │
  │  (Force Change)     │                      │
  ├────────────────────►│                      │
  │                     │                      │
  │                     │  Bypass State        │
  │                     │  Machine Rules       │
  │                     │                      │
  │                     │  Update Status       │
  │                     ├─────────────────────►│
  │                     │                      │
  │                     │  Log Event           │
  │                     │  (Actor: ADMIN)      │
  │                     ├─────────────────────►│
  │                     │                      │
  │  Return Updated     │                      │
  │  Booking            │                      │
  │◄────────────────────┤                      │
  │                     │                      │
```

## Data Model

```
┌─────────────────────────┐
│       Booking           │
├─────────────────────────┤
│ id (PK)                 │
│ customerName            │
│ serviceType             │
│ address                 │
│ status (ENUM)           │
│ providerId (FK)         │
│ providerName            │
│ createdAt               │
│ updatedAt               │
│ notes                   │
└───────────┬─────────────┘
            │
            │ 1:N
            │
┌───────────▼─────────────┐
│    BookingEvent         │
├─────────────────────────┤
│ id (PK)                 │
│ bookingId (FK)          │
│ fromStatus              │
│ toStatus                │
│ actor                   │
│ reason                  │
│ timestamp               │
└─────────────────────────┘

┌─────────────────────────┐
│       Provider          │
├─────────────────────────┤
│ id (PK)                 │
│ name                    │
│ serviceType             │
│ available               │
└─────────────────────────┘
```

## User Interface Flow

```
                    ┌──────────────┐
                    │  Home Page   │
                    │  /bookings   │
                    └──────┬───────┘
                           │
              ┌────────────┼────────────┐
              │                         │
              ▼                         ▼
    ┌──────────────────┐      ┌─────────────────┐
    │  Create Booking  │      │  View Booking   │
    │  /bookings/new   │      │  /bookings/{id} │
    └──────────────────┘      └────────┬────────┘
              │                         │
              │                         │
              │                    ┌────┴────┐
              │                    │         │
              │                    ▼         ▼
              │              Update      View
              │              Status     History
              │                    │         │
              │                    └────┬────┘
              │                         │
              └─────────────┬───────────┘
                            │
              ┌─────────────┼─────────────┐
              │                           │
              ▼                           ▼
    ┌──────────────────┐        ┌─────────────────┐
    │ Provider Panel   │        │   Admin Panel   │
    │ /providers/{id}  │        │     /admin      │
    └──────────────────┘        └─────────────────┘
         │                              │
         │                              │
    View/Reject                  Assign/Override
    Bookings                     All Bookings
```

## API Endpoint Structure

```
/api
├── /bookings
│   ├── POST /                    Create booking
│   ├── GET /                     List all bookings
│   ├── GET /{id}                 Get booking details
│   ├── POST /{id}/assign         Assign provider
│   ├── POST /{id}/status         Update status
│   ├── POST /{id}/cancel         Cancel booking
│   ├── POST /{id}/reject         Reject booking
│   ├── POST /{id}/override       Admin override
│   └── GET /{id}/history         Get audit trail
│
└── /providers
    ├── GET /                     List all providers
    ├── POST /                    Create provider
    └── GET /{id}/bookings        Get provider bookings
```

## Event Logging Flow

```
Every State Change
       │
       ▼
┌──────────────┐
│ Create Event │
│   Object     │
└──────┬───────┘
       │
       ├─ bookingId
       ├─ fromStatus
       ├─ toStatus
       ├─ actor (SYSTEM/CUSTOMER/PROVIDER/ADMIN)
       ├─ reason
       └─ timestamp
       │
       ▼
┌──────────────┐
│ Save to DB   │
│ (Audit Trail)│
└──────────────┘
       │
       ▼
┌──────────────┐
│ Queryable    │
│ via API/UI   │
└──────────────┘
```

## Deployment Architecture (Production)

```
┌─────────────────────────────────────────────────────┐
│                   Load Balancer                     │
└────────────┬────────────────────────┬────────────────┘
             │                        │
    ┌────────▼────────┐      ┌────────▼────────┐
    │  App Server 1   │      │  App Server 2   │
    │  (Spring Boot)  │      │  (Spring Boot)  │
    └────────┬────────┘      └────────┬────────┘
             │                        │
             └────────────┬───────────┘
                          │
              ┌───────────▼──────────────┐
              │   PostgreSQL Database    │
              │   (Master-Replica)       │
              └──────────────────────────┘
                          │
              ┌───────────▼──────────────┐
              │   Redis Cache            │
              │   (Session/Data)         │
              └──────────────────────────┘
```

---

## Key Design Principles

1. **Separation of Concerns**: Clear layers (Controller → Service → Repository)
2. **State Machine**: Enforced business rules for status transitions
3. **Event Sourcing**: Complete audit trail of all changes
4. **Idempotency**: Safe retry mechanisms
5. **Fail-Safe**: Graceful degradation on errors
6. **Observability**: Full logging and history tracking
