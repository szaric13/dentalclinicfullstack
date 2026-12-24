package com.dentalclinic.scheduling;

import com.dentalclinic.catalog.DentalService;
import com.dentalclinic.catalog.ServiceCatalogService;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.patient.PatientService;
import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import com.dentalclinic.scheduling.AppointmentHistoryEntry.Action;
import com.dentalclinic.shared.error.BusinessException;
import com.dentalclinic.shared.security.AuthenticatedUser;
import com.dentalclinic.shared.security.Role;
import com.dentalclinic.shared.time.ClinicClock;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.staff.DoctorService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Books and changes appointments.
 *
 * <p>Every write first locks the doctor's row, so all changes to one doctor's calendar happen one after another
 * and the availability check cannot be overtaken by another booking. Locks are always taken in the order doctor,
 * patient, which rules out deadlocks. READ_COMMITTED is required, and stated although it is PostgreSQL's default:
 * under REPEATABLE_READ a transaction that waited for the lock would still see the calendar from before the wait.
 */
@Service
@RequiredArgsConstructor
public class AppointmentService {

    /** Later than this before the start, a reminder is of no use. */
    private static final Duration LATEST_REMINDER = Duration.ofHours(2);

    private final AppointmentRepository appointments;
    private final AppointmentHistoryRepository history;
    private final AvailabilityService availability;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final ServiceCatalogService catalog;
    private final SchedulingPolicy policy;
    private final ClinicClock clock;
    private final ApplicationEventPublisher events;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    AppointmentResponse book(AuthenticatedUser patientUser, AppointmentRequest request) {
        Doctor doctor = doctorService.lockActive(request.doctorId());
        Patient patient = patientService.lock(patientUser.id());
        requireNoOtherVisitThatDay(patient.getId(), request.startDateTime(), null);
        return create(patientUser, doctor, patient, request.serviceId(), request.startDateTime(),
                request.patientNotes(), AppointmentStatus.SCHEDULED);
    }

    /** Booked by the doctor for someone who called or walked in; needs no confirmation. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    AppointmentResponse bookManually(AuthenticatedUser doctorUser, ManualAppointmentRequest request) {
        Doctor doctor = doctorService.lockActive(doctorUser.id());
        Patient patient = patientService.findOrCreateWalkIn(
                request.patientPhone(), request.patientFirstName(), request.patientLastName(),
                request.patientEmail());
        return create(doctorUser, doctor, patient, request.serviceId(), request.startDateTime(),
                request.patientNotes(), AppointmentStatus.CONFIRMED);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    AppointmentResponse reschedule(AuthenticatedUser user, Long appointmentId, LocalDateTime newStart) {
        Appointment appointment = lock(user, appointmentId);
        appointment.requireActive();
        requireNotice(user, appointment);
        doctorService.getActive(appointment.getDoctor().getId());
        Long patientId = patientService.lock(appointment.getPatient().getId()).getId();
        requireNoOtherVisitThatDay(patientId, newStart, appointmentId);
        int duration = appointment.getService().getDurationMinutes();
        requireFree(appointment.getDoctor().getId(), duration, newStart, appointmentId);

        AppointmentStatus from = appointment.getStatus();
        LocalDateTime previousStart = appointment.getStartDateTime();
        appointment.moveTo(newStart);
        record(appointment, Action.RESCHEDULED, from, previousStart, user);
        publish(AppointmentEvent.Type.RESCHEDULED, appointment, previousStart, user);
        return AppointmentResponse.from(appointment);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    void cancel(AuthenticatedUser user, Long appointmentId, String reason) {
        Appointment appointment = lock(user, appointmentId);
        appointment.requireActive();
        requireNotice(user, appointment);
        AppointmentStatus from = appointment.getStatus();
        appointment.cancel(reason == null || reason.isBlank() ? null : reason.strip());
        record(appointment, Action.CANCELLED, from, null, user);
        publish(AppointmentEvent.Type.CANCELLED, appointment, null, user);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    AppointmentResponse confirm(AuthenticatedUser user, Long appointmentId) {
        Appointment appointment = lock(user, appointmentId);
        AppointmentStatus from = appointment.getStatus();
        appointment.confirm(clock.now());
        record(appointment, Action.CONFIRMED, from, null, user);
        publish(AppointmentEvent.Type.CONFIRMED, appointment, null, user);
        return AppointmentResponse.from(appointment);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    AppointmentResponse markNoShow(AuthenticatedUser user, Long appointmentId) {
        Appointment appointment = lock(user, appointmentId);
        AppointmentStatus from = appointment.getStatus();
        appointment.markNoShow(clock.now());
        record(appointment, Action.NO_SHOW, from, null, user);
        return AppointmentResponse.from(appointment);
    }

    /** Called by the background job. Does nothing if the appointment was changed since the job selected it. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    void completeIfFinished(Long appointmentId) {
        Appointment appointment = lock(appointmentId);
        AppointmentStatus from = appointment.getStatus();
        if (from.isActive() && !appointment.getEndDateTime().isAfter(clock.now())) {
            appointment.complete();
            record(appointment, Action.COMPLETED, from, null, null);
        }
    }

    /**
     * Confirmed appointments of tomorrow, once the time for reminders has come, and what is left of today: the
     * application may not have been running yesterday. Only patients with an email address, because SMS is paid for.
     */
    @Transactional(readOnly = true)
    List<Long> findIdsToRemind() {
        LocalDateTime now = clock.now();
        List<Long> ids = new ArrayList<>();
        for (LocalDate day = clock.today(); !day.isAfter(clock.today().plusDays(1)); day = day.plusDays(1)) {
            LocalDateTime due = day.minusDays(1).atTime(policy.reminderTime());
            LocalDateTime from = Collections.max(List.of(day.atStartOfDay(), now.plus(LATEST_REMINDER)));
            if (!now.isBefore(due)) {
                ids.addAll(appointments.findIdsToRemind(from, day.plusDays(1).atStartOfDay(), utc(clock.toInstant(due))));
            }
        }
        return ids;
    }

    /** Called by the background job. Does nothing if the appointment was changed since the job selected it. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    void remindIfDue(Long appointmentId) {
        Appointment appointment = lock(appointmentId);
        if (findIdsToRemind().contains(appointmentId)) {
            record(appointment, Action.REMINDED, appointment.getStatus(), null, null);
            publish(AppointmentEvent.Type.REMINDER, appointment, null, null);
        }
    }

    @Transactional(readOnly = true)
    List<AppointmentResponse> getForPatient(Long patientId) {
        return appointments.findByPatientIdOrderByStartDateTimeDesc(patientId).stream()
                .map(AppointmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    List<AppointmentResponse> getForDoctor(Long doctorId) {
        return appointments.findByDoctorIdOrderByStartDateTimeDesc(doctorId).stream()
                .map(AppointmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    List<AppointmentHistoryResponse> getHistory(AuthenticatedUser user, Long appointmentId) {
        requireAccess(user, appointments.findById(appointmentId).orElseThrow(AppointmentService::notFound));
        return history.findByAppointmentIdOrderById(appointmentId).stream()
                .map(AppointmentHistoryResponse::from).toList();
    }

    /** For other modules; the entity is only usable inside the caller's transaction. */
    @Transactional(readOnly = true)
    public Appointment getForPatient(Long appointmentId, Long patientId) {
        Appointment appointment = appointments.findById(appointmentId).orElseThrow(AppointmentService::notFound);
        requireAccess(new AuthenticatedUser(patientId, Role.PATIENT), appointment);
        return appointment;
    }

    private AppointmentResponse create(AuthenticatedUser user, Doctor doctor, Patient patient, Long serviceId,
                                       LocalDateTime start, String notes, AppointmentStatus status) {
        DentalService service = catalog.getBookable(serviceId);
        if (!doctor.covers(service.getSpecialization())) {
            throw BusinessException.invalid("SERVICE_NOT_OFFERED",
                    "Doktor nema odgovarajuću specijalizaciju za ovu uslugu.");
        }
        requireFree(doctor.getId(), service.getDurationMinutes(), start, null);
        Appointment appointment = appointments.save(Appointment.builder()
                .patient(patient).doctor(doctor).service(service)
                .startDateTime(start).endDateTime(start.plusMinutes(service.getDurationMinutes()))
                .patientNotes(notes).status(status).build());
        record(appointment, Action.BOOKED, null, null, user);
        publish(AppointmentEvent.Type.BOOKED, appointment, null, user);
        return AppointmentResponse.from(appointment);
    }

    private Appointment lock(AuthenticatedUser user, Long appointmentId) {
        Appointment appointment = lock(appointmentId);
        requireAccess(user, appointment);
        return appointment;
    }

    private Appointment lock(Long appointmentId) {
        doctorService.lock(appointments.findDoctorId(appointmentId).orElseThrow(AppointmentService::notFound));
        return appointments.findById(appointmentId).orElseThrow(AppointmentService::notFound);
    }

    /** Someone else's appointment is reported as missing, so that ids cannot be probed. */
    private static void requireAccess(AuthenticatedUser user, Appointment appointment) {
        boolean allowed = switch (user.role()) {
            case PATIENT -> appointment.getPatient().getId().equals(user.id());
            case DOCTOR -> appointment.getDoctor().getId().equals(user.id());
            case ADMIN -> true;
        };
        if (!allowed) {
            throw notFound();
        }
    }

    private void requireFree(Long doctorId, int duration, LocalDateTime start, Long movedAppointmentId) {
        if (!availability.isFree(doctorId, duration, start, movedAppointmentId)) {
            throw BusinessException.conflict("SLOT_UNAVAILABLE", "Odabrani termin je zauzet ili nije dostupan.");
        }
    }

    private void requireNoOtherVisitThatDay(Long patientId, LocalDateTime start, Long movedAppointmentId) {
        LocalDateTime dayStart = start.toLocalDate().atStartOfDay();
        boolean hasVisit = appointments.findActiveOfPatient(patientId, dayStart, dayStart.plusDays(1)).stream()
                .anyMatch(a -> !a.getId().equals(movedAppointmentId));
        if (hasVisit) {
            throw BusinessException.conflict("PATIENT_ALREADY_BOOKED", "Već imate zakazan termin za ovaj dan.");
        }
    }

    private void requireNotice(AuthenticatedUser user, Appointment appointment) {
        Duration notice = user.role() == Role.PATIENT ? policy.patientNotice() : policy.doctorNotice();
        if (clock.instant().isAfter(clock.toInstant(appointment.getStartDateTime()).minus(notice))) {
            throw BusinessException.conflict("NOTICE_TOO_SHORT", notice.isZero()
                    ? "Termin je već počeo."
                    : "Izmena nije moguća manje od " + notice.toHours() + "h pre termina.");
        }
    }

    private void record(Appointment a, Action action, AppointmentStatus from, LocalDateTime previousStart,
                        AuthenticatedUser user) {
        history.save(AppointmentHistoryEntry.builder()
                .appointmentId(a.getId()).action(action).fromStatus(from).toStatus(a.getStatus())
                .previousStart(previousStart).start(a.getStartDateTime())
                .actorRole(user == null ? "SYSTEM" : user.role().name()).actorId(user == null ? null : user.id())
                .reason(action == Action.CANCELLED ? a.getCancellationReason() : null)
                .occurredAt(utc(clock.instant())).build());
    }

    private void publish(AppointmentEvent.Type type, Appointment a, LocalDateTime previousStart,
                         AuthenticatedUser user) {
        events.publishEvent(AppointmentEvent.of(type, a, previousStart,
                user != null && user.role() == Role.PATIENT));
    }

    private static LocalDateTime utc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private static BusinessException notFound() {
        return BusinessException.notFound("APPOINTMENT_NOT_FOUND", "Termin nije pronađen.");
    }
}
