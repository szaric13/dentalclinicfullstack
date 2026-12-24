package com.dentalclinic.catalog;

import java.math.BigDecimal;

record ServiceAdministrationResponse(Long id, String name, String description, Integer durationMinutes,
                                     BigDecimal price, String specialization, boolean active) {

    static ServiceAdministrationResponse from(DentalService s) {
        return new ServiceAdministrationResponse(s.getId(), s.getName(), s.getDescription(), s.getDurationMinutes(),
                s.getPrice(), s.getSpecialization(), s.getActive());
    }
}
