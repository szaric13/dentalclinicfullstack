package com.dentalclinic.scheduling;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.staff.Doctor;

import java.time.LocalDateTime;

/**
 * Published inside the transaction that changed the appointment, or recorded that a reminder is due, so listeners
 * can take part in it.
 * Carries plain data, so they need nothing from this module but the event.
 *
 * @param previousStart set only when the appointment was moved
 * @param byPatient     whether the patient, and not the clinic, made the change
 */
public record AppointmentEvent(Type type, Long appointmentId, Party patient, Party doctor, String serviceName,
                               LocalDateTime start, LocalDateTime previousStart, String reason, boolean byPatient) {

    public enum Type { BOOKED, CONFIRMED, RESCHEDULED, CANCELLED, REMINDER }

    public record Party(String name, String email, String phone) {
    }

    static AppointmentEvent of(Type type, Appointment a, LocalDateTime previousStart, boolean byPatient) {
        Patient p = a.getPatient();
        Doctor d = a.getDoctor();
        return new AppointmentEvent(type, a.getId(),
                new Party(p.getFullName(), p.getEmail(), p.getPhone()),
                new Party(d.getFullName(), d.getEmail(), d.getPhone()),
                a.getService().getName(), a.getStartDateTime(), previousStart, a.getCancellationReason(), byPatient);
    }
}
