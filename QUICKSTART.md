# Quick Start Guide

## Running the Application

### Option 1: Using the run script (Recommended)
```bash
run.bat
```

### Option 2: Using Maven directly
```bash
mvn spring-boot:run
```

### Option 3: Build and run JAR
```bash
mvn clean package
java -jar target/home-services-1.0.0.jar
```

## Access Points

- **Main Application**: http://localhost:8080
- **H2 Database Console**: http://localhost:8080/h2-console

## Pre-loaded Data

The system comes with 3 providers:
1. John's Plumbing (ID: 1) - Plumbing services
2. Elite Electricians (ID: 2) - Electrical services
3. Clean Sweep (ID: 3) - Cleaning services

## Quick Test Flow

### 1. Create a Booking
- Navigate to http://localhost:8080/bookings/new
- Enter:
  - Customer Name: "Alice Smith"
  - Service Type: "Plumbing"
  - Address: "456 Oak Avenue"
- Click "Create Booking"
- Notice: Provider is auto-assigned!

### 2. View Booking Details
- You'll be redirected to the booking detail page
- See the complete booking information
- View the booking history (audit trail)

### 3. Provider Actions
- Navigate to http://localhost:8080/providers/1
- See all bookings assigned to "John's Plumbing"
- Click "View" on a booking
- Click "Start Service" to move to IN_PROGRESS
- Click "Mark Complete" to finish the booking

### 4. Test Rejection Flow
- Create another booking for "Plumbing"
- Go to provider dashboard: http://localhost:8080/providers/1
- Click "Reject" on the booking
- Enter a reason (e.g., "Fully booked")
- System will attempt to reassign to another provider

### 5. Admin Panel
- Navigate to http://localhost:8080/admin
- See all bookings and providers
- Click "Assign" to manually assign a provider
- Click "Override" to force a status change
- All actions are logged in booking history

## API Testing

### Create Booking via API
```bash
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -d "{\"customerName\":\"Bob Johnson\",\"serviceType\":\"Electrical\",\"address\":\"789 Pine St\"}"
```

### Get All Bookings
```bash
curl http://localhost:8080/api/bookings
```

### View Booking History
```bash
curl http://localhost:8080/api/bookings/1/history
```

### Cancel Booking
```bash
curl -X POST http://localhost:8080/api/bookings/1/cancel \
  -H "Content-Type: application/json" \
  -d "{\"reason\":\"Changed my mind\",\"actor\":\"CUSTOMER\"}"
```

## Troubleshooting

### Port 8080 already in use
Edit `src/main/resources/application.properties` and change:
```
server.port=8081
```

### Build fails
Ensure you have:
- Java 17 or higher: `java -version`
- Maven 3.6+: `mvn -version`

### Database issues
The H2 database is in-memory and resets on restart. This is intentional for easy testing.

## Next Steps

1. Explore the complete booking lifecycle
2. Test edge cases (cancellations, rejections)
3. Use the admin panel for manual interventions
4. Check the booking history to see the audit trail
5. Review the code to understand the implementation

## Support

For questions, refer to the main README.md or contact: gaurav@cleanfanatics.com
