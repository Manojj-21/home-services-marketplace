package com.marketplace;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingService {
    private final BookingRepository bookingRepo;
    private final ProviderRepository providerRepo;
    private final BookingEventRepository eventRepo;

    @Transactional
    public Booking createBooking(String customerName, String serviceType, String address) {
        Booking booking = new Booking();
        booking.setCustomerName(customerName);
        booking.setServiceType(serviceType);
        booking.setAddress(address);
        booking = bookingRepo.save(booking);
        
        logEvent(booking.getId(), null, Booking.BookingStatus.PENDING, "SYSTEM", "Booking created");
        
        // Auto-assign if provider available
        List<Provider> providers = providerRepo.findByServiceTypeAndAvailable(serviceType, true);
        if (!providers.isEmpty()) {
            assignProvider(booking.getId(), providers.get(0).getId(), "SYSTEM");
        }
        
        return booking;
    }

    @Transactional
    public Booking assignProvider(Long bookingId, Long providerId, String actor) {
        Booking booking = bookingRepo.findById(bookingId).orElseThrow();
        Provider provider = providerRepo.findById(providerId).orElseThrow();
        
        Booking.BookingStatus oldStatus = booking.getStatus();
        booking.setProviderId(providerId);
        booking.setProviderName(provider.getName());
        booking.setStatus(Booking.BookingStatus.ASSIGNED);
        booking = bookingRepo.save(booking);
        
        logEvent(bookingId, oldStatus, Booking.BookingStatus.ASSIGNED, actor, "Provider assigned");
        return booking;
    }

    @Transactional
    public Booking updateStatus(Long bookingId, Booking.BookingStatus newStatus, String actor, String reason) {
        Booking booking = bookingRepo.findById(bookingId).orElseThrow();
        Booking.BookingStatus oldStatus = booking.getStatus();
        
        if (!isValidTransition(oldStatus, newStatus)) {
            throw new IllegalStateException("Invalid status transition from " + oldStatus + " to " + newStatus);
        }
        
        booking.setStatus(newStatus);
        booking.setNotes(reason);
        booking = bookingRepo.save(booking);
        
        logEvent(bookingId, oldStatus, newStatus, actor, reason);
        return booking;
    }

    @Transactional
    public Booking cancelBooking(Long bookingId, String actor, String reason) {
        return updateStatus(bookingId, Booking.BookingStatus.CANCELLED, actor, reason);
    }

    @Transactional
    public Booking rejectBooking(Long bookingId, String actor, String reason) {
        Booking booking = updateStatus(bookingId, Booking.BookingStatus.REJECTED, actor, reason);
        
        // Retry assignment
        List<Provider> providers = providerRepo.findByServiceTypeAndAvailable(booking.getServiceType(), true);
        for (Provider p : providers) {
            if (!p.getId().equals(booking.getProviderId())) {
                booking.setProviderId(null);
                booking.setProviderName(null);
                booking.setStatus(Booking.BookingStatus.PENDING);
                bookingRepo.save(booking);
                assignProvider(bookingId, p.getId(), "SYSTEM");
                break;
            }
        }
        
        return booking;
    }

    @Transactional
    public Booking adminOverride(Long bookingId, Booking.BookingStatus newStatus, String reason) {
        Booking booking = bookingRepo.findById(bookingId).orElseThrow();
        Booking.BookingStatus oldStatus = booking.getStatus();
        
        booking.setStatus(newStatus);
        booking.setNotes(reason);
        booking = bookingRepo.save(booking);
        
        logEvent(bookingId, oldStatus, newStatus, "ADMIN", "Admin override: " + reason);
        return booking;
    }

    public List<Booking> getAllBookings() {
        return bookingRepo.findAll();
    }

    public List<Booking> getProviderBookings(Long providerId) {
        return bookingRepo.findByProviderId(providerId);
    }

    public List<BookingEvent> getBookingHistory(Long bookingId) {
        return eventRepo.findByBookingIdOrderByTimestampDesc(bookingId);
    }

    private void logEvent(Long bookingId, Booking.BookingStatus from, Booking.BookingStatus to, String actor, String reason) {
        BookingEvent event = new BookingEvent();
        event.setBookingId(bookingId);
        event.setFromStatus(from);
        event.setToStatus(to);
        event.setActor(actor);
        event.setReason(reason);
        eventRepo.save(event);
    }

    private boolean isValidTransition(Booking.BookingStatus from, Booking.BookingStatus to) {
        return switch (from) {
            case PENDING -> to == Booking.BookingStatus.ASSIGNED || to == Booking.BookingStatus.CANCELLED;
            case ASSIGNED -> to == Booking.BookingStatus.IN_PROGRESS || to == Booking.BookingStatus.CANCELLED || to == Booking.BookingStatus.REJECTED;
            case IN_PROGRESS -> to == Booking.BookingStatus.COMPLETED || to == Booking.BookingStatus.CANCELLED;
            case COMPLETED, CANCELLED, REJECTED -> false;
        };
    }
}
