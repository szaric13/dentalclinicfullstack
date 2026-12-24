package com.dentalclinic.staff;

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
class DoctorAdministrationService {

    private final DoctorRepository doctors;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    List<DoctorAccountResponse> getAll() {
        return doctors.findByDeletedFalseOrderById().stream().map(DoctorAccountResponse::from).toList();
    }

    /** The doctor receives a link to choose a password; until then nobody can sign in. */
    @Transactional
    DoctorAccountResponse create(AuthenticatedUser admin, DoctorRequest request) {
        if (doctors.existsByEmailIgnoreCase(request.email())) {
            throw BusinessException.conflict("EMAIL_TAKEN", "Email već postoji.");
        }
        Doctor doctor = doctors.save(Doctor.builder()
                .firstName(request.firstName().strip()).lastName(request.lastName().strip())
                .email(request.email()).specialization(request.specialization()).phone(request.phone())
                .password("").active(true).deleted(false).build());
        events.publishEvent(new DoctorCreated(doctor.getId()));
        audit(Action.DOCTOR_CREATED, admin, doctor.getId());
        return DoctorAccountResponse.from(doctor);
    }

    /** Existing appointments stay, also those for services that the doctor no longer performs. */
    @Transactional
    DoctorAccountResponse changeSpecialization(AuthenticatedUser admin, Long id, String specialization) {
        Doctor doctor = get(id);
        doctor.setSpecialization(specialization.strip());
        audit(Action.DOCTOR_CHANGED, admin, id);
        return DoctorAccountResponse.from(doctor);
    }

    /** Existing appointments stay; an administrator can cancel them. */
    @Transactional
    DoctorAccountResponse setActive(AuthenticatedUser admin, Long id, boolean active) {
        if (!active && admin.id().equals(id)) {
            throw BusinessException.conflict("CANNOT_DEACTIVATE_SELF", "Ne možete deaktivirati sopstveni nalog.");
        }
        Doctor doctor = get(id);
        doctor.setActive(active);
        audit(active ? Action.DOCTOR_ACTIVATED : Action.DOCTOR_DEACTIVATED, admin, id);
        return DoctorAccountResponse.from(doctor);
    }

    private Doctor get(Long id) {
        return doctors.findById(id).filter(d -> !d.getDeleted())
                .orElseThrow(() -> BusinessException.notFound("DOCTOR_NOT_FOUND", "Doktor nije pronađen."));
    }

    private void audit(Action action, AuthenticatedUser admin, Long doctorId) {
        events.publishEvent(new AuditEvent(action, admin, "doctor " + doctorId));
    }
}
