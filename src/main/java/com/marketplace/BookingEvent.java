package com.marketplace;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class BookingEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private Long bookingId;
    
    @Enumerated(EnumType.STRING)
    private Booking.BookingStatus fromStatus;
    
    @Enumerated(EnumType.STRING)
    private Booking.BookingStatus toStatus;
    
    private String actor;
    private String reason;
    private LocalDateTime timestamp = LocalDateTime.now();
}
