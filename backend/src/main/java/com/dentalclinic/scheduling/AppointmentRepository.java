package com.dentalclinic.scheduling;

import com.dentalclinic.patient.Patient;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    String ACTIVE = "a.status in (com.dentalclinic.scheduling.Appointment.AppointmentStatus.SCHEDULED, "
            + "com.dentalclinic.scheduling.Appointment.AppointmentStatus.CONFIRMED)";

    /** Reads only the id: loading the entity before the doctor is locked would cache a stale copy of it. */
    @Query("select a.doctor.id from Appointment a where a.id = :id")
    Optional<Long> findDoctorId(Long id);

    @EntityGraph(attributePaths = {"patient", "doctor", "service"})
    List<Appointment> findByPatientIdOrderByStartDateTimeDesc(Long patientId);

    @EntityGraph(attributePaths = {"patient", "doctor", "service"})
    List<Appointment> findByDoctorIdOrderByStartDateTimeDesc(Long doctorId);

    boolean existsByDoctorIdAndPatientId(Long doctorId, Long patientId);

    @Query("select p from Patient p where exists "
            + "(select a.id from Appointment a where a.patient = p and a.doctor.id = :doctorId) order by p.id")
    List<Patient> findPatientsOfDoctor(Long doctorId);

    @Query("select a from Appointment a where a.doctor.id = :doctorId and " + ACTIVE
            + " and a.startDateTime < :to and a.endDateTime > :from")
    List<Appointment> findActiveOfDoctor(Long doctorId, LocalDateTime from, LocalDateTime to);

    @Query("select a from Appointment a where a.patient.id = :patientId and " + ACTIVE
            + " and a.startDateTime >= :from and a.startDateTime < :to")
    List<Appointment> findActiveOfPatient(Long patientId, LocalDateTime from, LocalDateTime to);

    @Query("select count(a) from Appointment a where " + ACTIVE
            + " and a.startDateTime < :to and a.endDateTime > :from")
    long countActive(LocalDateTime from, LocalDateTime to);

    @Query("select a.id from Appointment a where " + ACTIVE + " and a.endDateTime <= :now")
    List<Long> findFinishedIds(LocalDateTime now);

    /**
     * Whoever booked, moved or confirmed an appointment since the reminder became due has just heard of it, and
     * whoever was reminded needs no second one. Both are in the history.
     *
     * @param since UTC, like everything in the history
     */
    @Query("""
            select a.id from Appointment a
            where a.status = com.dentalclinic.scheduling.Appointment.AppointmentStatus.CONFIRMED
            and a.startDateTime >= :from and a.startDateTime < :to and a.patient.email is not null
            and not exists (select h.id from AppointmentHistoryEntry h
                            where h.appointmentId = a.id and h.occurredAt >= :since)
            order by a.startDateTime""")
    List<Long> findIdsToRemind(LocalDateTime from, LocalDateTime to, LocalDateTime since);
}
