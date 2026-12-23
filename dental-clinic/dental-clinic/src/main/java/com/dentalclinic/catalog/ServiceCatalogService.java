package com.dentalclinic.catalog;

import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServiceCatalogService {

    private final DentalServiceRepository services;

    public List<DentalService> getAvailableServices() {
        return services.findByActiveTrueAndDeletedFalseOrderById();
    }

    /** A service that can be booked now; retired services stay visible only in old appointments. */
    public DentalService getBookable(Long id) {
        return services.findById(id)
                .filter(s -> s.getActive() && !s.getDeleted())
                .orElseThrow(() -> BusinessException.notFound("SERVICE_NOT_FOUND", "Usluga nije pronađena."));
    }
}
