package com.dentalclinic.catalog;

import com.dentalclinic.shared.audit.AuditEvent;
import com.dentalclinic.shared.audit.AuditEvent.Action;
import com.dentalclinic.shared.error.BusinessException;
import com.dentalclinic.shared.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
class ServiceAdministrationService {

    private final DentalServiceRepository services;
    private final ApplicationEventPublisher events;

    /** Also those that are switched off. */
    @Transactional(readOnly = true)
    List<ServiceAdministrationResponse> getAll() {
        return services.findByDeletedFalseOrderById().stream().map(ServiceAdministrationResponse::from).toList();
    }

    @Transactional
    ServiceAdministrationResponse create(AuthenticatedUser admin, ServiceRequest request) {
        DentalService service = new DentalService();
        apply(request, service);
        services.save(service);
        events.publishEvent(new AuditEvent(Action.SERVICE_CREATED, admin, "service " + service.getId()));
        return ServiceAdministrationResponse.from(service);
    }

    /** Appointments keep the time they were booked for, even if the service now takes longer. */
    @Transactional
    ServiceAdministrationResponse change(AuthenticatedUser admin, Long id, ServiceRequest request) {
        DentalService service = services.findById(id).filter(s -> !s.getDeleted())
                .orElseThrow(() -> BusinessException.notFound("SERVICE_NOT_FOUND", "Usluga nije pronađena."));
        apply(request, service);
        events.publishEvent(new AuditEvent(Action.SERVICE_CHANGED, admin, "service " + id));
        return ServiceAdministrationResponse.from(service);
    }

    private static void apply(ServiceRequest request, DentalService service) {
        service.setName(request.name().strip());
        service.setDescription(request.description() == null || request.description().isBlank()
                ? null : request.description().strip());
        service.setDurationMinutes(request.durationMinutes());
        service.setPrice(request.price());
        service.setSpecialization(request.specialization().strip());
        service.setActive(request.active());
    }
}
