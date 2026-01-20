package com.marketplace;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final ProviderRepository providerRepo;

    @Override
    public void run(String... args) {
        Provider p1 = new Provider();
        p1.setName("John's Plumbing");
        p1.setServiceType("Plumbing");
        providerRepo.save(p1);

        Provider p2 = new Provider();
        p2.setName("Elite Electricians");
        p2.setServiceType("Electrical");
        providerRepo.save(p2);

        Provider p3 = new Provider();
        p3.setName("Clean Sweep");
        p3.setServiceType("Cleaning");
        providerRepo.save(p3);
    }
}
