package com.dentalclinic.catalog;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ServiceCatalogService {

    private final DentalServiceRepository serviceRepository;

    public List<DentalService> getAvailableServices() {
        return serviceRepository.findByActiveTrueAndDeletedFalse();
    }

    public DentalService getById(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usluga nije pronađena"));
    }
}