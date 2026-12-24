package com.dentalclinic.catalog;

import java.math.BigDecimal;

record ServiceResponse(Long id, String name, String description, Integer durationMinutes, BigDecimal price,
                       String specialization) {

    static ServiceResponse from(DentalService s) {
        return new ServiceResponse(s.getId(), s.getName(), s.getDescription(), s.getDurationMinutes(),
                s.getPrice(), s.getSpecialization());
    }
}
