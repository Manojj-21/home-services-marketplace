package com.marketplace;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String customerName;
    private String serviceType;
    private String address;
    
    @Enumerated(EnumType.STRING)
    private BookingStatus status = BookingStatus.PENDING;
    
    private Long providerId;
    private String providerName;
    
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();
    
    private String notes;
    
    public enum BookingStatus {
        PENDING, ASSIGNED, IN_PROGRESS, COMPLETED, CANCELLED, REJECTED
    }
}
