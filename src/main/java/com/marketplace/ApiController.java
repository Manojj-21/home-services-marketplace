package com.marketplace;

import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {
    private final BookingService bookingService;
    private final ProviderRepository providerRepo;

    @PostMapping("/bookings")
    public Booking createBooking(@RequestBody Map<String, String> request) {
        return bookingService.createBooking(
            request.get("customerName"),
            request.get("serviceType"),
            request.get("address")
        );
    }

    @GetMapping("/bookings")
    public List<Booking> getAllBookings() {
        return bookingService.getAllBookings();
    }

    @GetMapping("/bookings/{id}")
    public Booking getBooking(@PathVariable Long id) {
        return bookingService.getAllBookings().stream()
            .filter(b -> b.getId().equals(id))
            .findFirst()
            .orElseThrow();
    }

    @PostMapping("/bookings/{id}/assign")
    public Booking assignProvider(@PathVariable Long id, @RequestBody Map<String, Long> request) {
        return bookingService.assignProvider(id, request.get("providerId"), "ADMIN");
    }

    @PostMapping("/bookings/{id}/status")
    public Booking updateStatus(@PathVariable Long id, @RequestBody Map<String, String> request) {
        return bookingService.updateStatus(
            id,
            Booking.BookingStatus.valueOf(request.get("status")),
            request.getOrDefault("actor", "USER"),
            request.getOrDefault("reason", "")
        );
    }

    @PostMapping("/bookings/{id}/cancel")
    public Booking cancelBooking(@PathVariable Long id, @RequestBody Map<String, String> request) {
        return bookingService.cancelBooking(
            id,
            request.getOrDefault("actor", "CUSTOMER"),
            request.getOrDefault("reason", "")
        );
    }

    @PostMapping("/bookings/{id}/reject")
    public Booking rejectBooking(@PathVariable Long id, @RequestBody Map<String, String> request) {
        return bookingService.rejectBooking(
            id,
            request.getOrDefault("actor", "PROVIDER"),
            request.getOrDefault("reason", "")
        );
    }

    @PostMapping("/bookings/{id}/override")
    public Booking adminOverride(@PathVariable Long id, @RequestBody Map<String, String> request) {
        return bookingService.adminOverride(
            id,
            Booking.BookingStatus.valueOf(request.get("status")),
            request.getOrDefault("reason", "")
        );
    }

    @GetMapping("/bookings/{id}/history")
    public List<BookingEvent> getHistory(@PathVariable Long id) {
        return bookingService.getBookingHistory(id);
    }

    @GetMapping("/providers")
    public List<Provider> getAllProviders() {
        return providerRepo.findAll();
    }

    @GetMapping("/providers/{id}/bookings")
    public List<Booking> getProviderBookings(@PathVariable Long id) {
        return bookingService.getProviderBookings(id);
    }

    @PostMapping("/providers")
    public Provider createProvider(@RequestBody Provider provider) {
        return providerRepo.save(provider);
    }
}
