package com.marketplace;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class Provider {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String name;
    private String serviceType;
    private boolean available = true;
}
