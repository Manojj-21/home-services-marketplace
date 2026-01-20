package com.marketplace;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class WebController {
    private final BookingService bookingService;
    private final ProviderRepository providerRepo;

    @GetMapping("/")
    public String home() {
        return "redirect:/bookings";
    }

    @GetMapping("/bookings")
    public String listBookings(Model model) {
        model.addAttribute("bookings", bookingService.getAllBookings());
        return "bookings";
    }

    @GetMapping("/bookings/new")
    public String newBookingForm(Model model) {
        return "new-booking";
    }

    @GetMapping("/bookings/{id}")
    public String viewBooking(@PathVariable Long id, Model model) {
        Booking booking = bookingService.getAllBookings().stream()
            .filter(b -> b.getId().equals(id))
            .findFirst()
            .orElseThrow();
        model.addAttribute("booking", booking);
        model.addAttribute("history", bookingService.getBookingHistory(id));
        return "booking-detail";
    }

    @GetMapping("/providers/{id}")
    public String providerDashboard(@PathVariable Long id, Model model) {
        Provider provider = providerRepo.findById(id).orElseThrow();
        model.addAttribute("provider", provider);
        model.addAttribute("bookings", bookingService.getProviderBookings(id));
        return "provider-dashboard";
    }

    @GetMapping("/admin")
    public String adminPanel(Model model) {
        model.addAttribute("bookings", bookingService.getAllBookings());
        model.addAttribute("providers", providerRepo.findAll());
        return "admin";
    }
}
