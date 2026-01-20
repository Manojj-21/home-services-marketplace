package com.marketplace;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByStatus(Booking.BookingStatus status);
    List<Booking> findByProviderId(Long providerId);
}

interface ProviderRepository extends JpaRepository<Provider, Long> {
    List<Provider> findByServiceTypeAndAvailable(String serviceType, boolean available);
}

interface BookingEventRepository extends JpaRepository<BookingEvent, Long> {
    List<BookingEvent> findByBookingIdOrderByTimestampDesc(Long bookingId);
}
