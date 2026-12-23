package com.dentalclinic.scheduling;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.patient.PatientService;
import com.dentalclinic.shared.audit.AuditEvent;
import com.dentalclinic.shared.audit.AuditEvent.Action;
import com.dentalclinic.shared.security.AuthenticatedUser;
import com.dentalclinic.shared.security.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Doctors see the patients who have, or had, an appointment with them; administrators see all. */
@Service
@RequiredArgsConstructor
class DoctorPatientService {

    private final AppointmentRepository appointments;
    private final PatientService patientService;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    List<PatientResponse> getAll(AuthenticatedUser user) {
        List<Patient> visible = user.role() == Role.ADMIN
                ? patientService.getAll() : appointments.findPatientsOfDoctor(user.id());
        return visible.stream().map(PatientResponse::from).toList();
    }

    @Transactional(readOnly = true)
    PatientResponse get(AuthenticatedUser user, Long patientId) {
        requireAccess(user, patientId);
        return PatientResponse.from(patientService.getById(patientId));
    }

    @Transactional
    PatientResponse change(AuthenticatedUser user, Long patientId, PatientRequest request) {
        requireAccess(user, patientId);
        Patient patient = patientService.changeByClinic(patientId, request.phone(), request.firstName(),
                request.lastName(), request.email());
        events.publishEvent(new AuditEvent(Action.PATIENT_CHANGED, user, "patient " + patientId));
        return PatientResponse.from(patient);
    }

    /** Somebody else's patient is reported as missing, so that ids cannot be probed. */
    private void requireAccess(AuthenticatedUser user, Long patientId) {
        if (user.role() != Role.ADMIN && !appointments.existsByDoctorIdAndPatientId(user.id(), patientId)) {
            throw PatientService.notFound();
        }
    }
}
