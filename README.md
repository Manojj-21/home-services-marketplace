# Home Services Marketplace - Booking System

A minimal, production-ready booking lifecycle management system for an on-demand home services marketplace.

## Overview

This system manages the complete booking lifecycle from creation to completion, handling provider assignments, state transitions, failures, and manual interventions.

## Architecture & Design Decisions

### 1. Technology Stack
- **Spring Boot 3.2**: Rapid development, production-ready features
- **H2 Database**: In-memory database for easy setup and testing
- **JPA/Hibernate**: ORM for clean data access
- **Thymeleaf**: Server-side rendering for simple UI
- **Lombok**: Reduces boilerplate code

**Trade-off**: H2 is not production-ready for scale. For production, migrate to PostgreSQL/MySQL by changing `application.properties`.

### 2. State Machine Design

**Booking Lifecycle States**:
```
PENDING → ASSIGNED → IN_PROGRESS → COMPLETED
    ↓         ↓           ↓
CANCELLED  REJECTED   CANCELLED
```

**State Transition Rules**:
- `PENDING`: Can move to ASSIGNED or CANCELLED
- `ASSIGNED`: Can move to IN_PROGRESS, CANCELLED, or REJECTED
- `IN_PROGRESS`: Can move to COMPLETED or CANCELLED
- `COMPLETED/CANCELLED/REJECTED`: Terminal states (no transitions)

**Design Decision**: Strict state validation prevents invalid transitions. Admin override bypasses this for manual intervention.

### 3. Provider Assignment Strategy

**Auto-Assignment**: When a booking is created, the system automatically assigns the first available provider matching the service type.

**Retry Logic**: If a provider rejects a booking, the system automatically attempts to assign another available provider.

**Trade-off**: Simple round-robin assignment. For production, implement:
- Provider rating/preference
- Geographic proximity
- Load balancing
- Provider acceptance workflow

### 4. Failure Handling

**Cancellations**:
- Customer can cancel at any stage (PENDING, ASSIGNED, IN_PROGRESS)
- Provider can reject only at ASSIGNED stage
- Both actions are logged with reasons

**No-Show Handling**:
- Admin can manually override status to handle no-shows
- All overrides are logged with actor and reason

**Retry Logic**:
- Automatic reassignment on provider rejection
- Falls back to PENDING if no providers available

### 5. Observability

**Event Logging**: Every state transition is logged in `BookingEvent` table with:
- Timestamp
- From/To status
- Actor (SYSTEM, CUSTOMER, PROVIDER, ADMIN)
- Reason

**Audit Trail**: Complete booking history viewable in UI and via API.

### 6. Data Model

**Entities**:
- `Booking`: Core booking entity with status, customer, provider info
- `Provider`: Service provider with availability flag
- `BookingEvent`: Audit log for all state changes

**Trade-off**: Denormalized provider name in Booking for query performance. For production, use proper foreign keys and joins.

### 7. API Design

**RESTful Endpoints**:
- `POST /api/bookings`: Create booking
- `GET /api/bookings`: List all bookings
- `POST /api/bookings/{id}/status`: Update status
- `POST /api/bookings/{id}/cancel`: Cancel booking
- `POST /api/bookings/{id}/reject`: Reject booking (provider)
- `POST /api/bookings/{id}/override`: Admin override
- `GET /api/bookings/{id}/history`: View audit trail

**Design Decision**: Separate endpoints for different actions (cancel, reject, override) for clarity and authorization control.

### 8. UI Design

**Three Main Interfaces**:
1. **Customer View** (`/bookings`): Create and view bookings
2. **Provider Dashboard** (`/providers/{id}`): View assigned bookings, accept/reject
3. **Admin Panel** (`/admin`): Manual assignment, status override, system monitoring

**Trade-off**: Minimal styling for functionality focus. Production needs proper authentication, authorization, and polished UI.

## Assumptions

1. **No Authentication**: All endpoints are open. Production needs OAuth2/JWT.
2. **Single Tenant**: No multi-tenancy support.
3. **Synchronous Processing**: All operations are synchronous. Production needs async processing for notifications, etc.
4. **In-Memory Database**: Data lost on restart. Use persistent database for production.
5. **No Payment Integration**: Assumes payment handled separately.
6. **No Real-time Updates**: UI requires manual refresh. Production needs WebSocket/SSE.
7. **No Notification System**: No email/SMS notifications implemented.

## Setup & Running

### Prerequisites
- Java 17 or higher
- Maven 3.6+

### Installation

1. **Clone/Extract the project**
```bash
cd home-services-marketplace
```

2. **Build the project**
```bash
mvn clean install
```

3. **Run the application**
```bash
mvn spring-boot:run
```

4. **Access the application**
- Web UI: http://localhost:8080
- H2 Console: http://localhost:8080/h2-console
  - JDBC URL: `jdbc:h2:mem:marketplace`
  - Username: `sa`
  - Password: (leave empty)

### Quick Start

1. **Create a Booking**:
   - Go to http://localhost:8080/bookings/new
   - Fill in customer name, service type, and address
   - Submit (auto-assigns provider if available)

2. **Provider Workflow**:
   - Go to http://localhost:8080/providers/1 (or 2, 3)
   - View assigned bookings
   - Accept (start service) or reject bookings

3. **Admin Panel**:
   - Go to http://localhost:8080/admin
   - Manually assign providers
   - Override booking status
   - Monitor all bookings

## Testing the System

### Test Scenario 1: Happy Path
1. Create booking for "Plumbing" service
2. System auto-assigns "John's Plumbing"
3. Provider starts service (IN_PROGRESS)
4. Provider completes service (COMPLETED)

### Test Scenario 2: Provider Rejection
1. Create booking for "Electrical" service
2. System assigns "Elite Electricians"
3. Provider rejects booking
4. System attempts reassignment (falls back to PENDING if no other providers)

### Test Scenario 3: Customer Cancellation
1. Create booking
2. Customer cancels before completion
3. Booking moves to CANCELLED state

### Test Scenario 4: Admin Override
1. Create booking in any state
2. Admin overrides status to any other state
3. Action logged in booking history

## API Examples

### Create Booking
```bash
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -d '{"customerName":"John Doe","serviceType":"Plumbing","address":"123 Main St"}'
```

### Update Status
```bash
curl -X POST http://localhost:8080/api/bookings/1/status \
  -H "Content-Type: application/json" \
  -d '{"status":"IN_PROGRESS","actor":"PROVIDER","reason":"Started work"}'
```

### View History
```bash
curl http://localhost:8080/api/bookings/1/history
```

## Production Considerations

### Must-Have for Production:
1. **Authentication & Authorization**: Implement Spring Security with role-based access
2. **Persistent Database**: PostgreSQL with connection pooling
3. **Async Processing**: Use Spring @Async or message queues (RabbitMQ/Kafka)
4. **Notification System**: Email/SMS for booking updates
5. **Real-time Updates**: WebSocket for live status updates
6. **API Rate Limiting**: Prevent abuse
7. **Monitoring**: Prometheus + Grafana for metrics
8. **Logging**: Centralized logging (ELK stack)
9. **Error Handling**: Global exception handler with proper error responses
10. **Testing**: Unit tests, integration tests, E2E tests

### Nice-to-Have:
1. **Provider Matching Algorithm**: Smart assignment based on ratings, location, availability
2. **Scheduling**: Book services for future dates/times
3. **Payment Integration**: Stripe/PayPal integration
4. **Review System**: Customer ratings and reviews
5. **Mobile App**: Native iOS/Android apps
6. **Analytics Dashboard**: Business metrics and insights

## Project Structure
```
src/main/java/com/marketplace/
├── HomeServicesApplication.java    # Main application
├── Booking.java                    # Booking entity
├── Provider.java                   # Provider entity
├── BookingEvent.java               # Audit log entity
├── Repositories.java               # JPA repositories
├── BookingService.java             # Business logic
├── ApiController.java              # REST API
├── WebController.java              # Web UI controller
└── DataInitializer.java            # Sample data

src/main/resources/
├── application.properties          # Configuration
└── templates/                      # Thymeleaf templates
    ├── bookings.html
    ├── new-booking.html
    ├── booking-detail.html
    ├── provider-dashboard.html
    └── admin.html
```

## Contact
For questions or issues, contact: gaurav@cleanfanatics.com

## License
This is a demonstration project for interview purposes.
