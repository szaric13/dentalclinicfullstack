package com.dentalclinic.support;

import com.dentalclinic.catalog.DentalService;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.scheduling.Appointment;
import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import com.dentalclinic.scheduling.DoctorWorkingHours;
import com.dentalclinic.staff.Doctor;
import jakarta.persistence.EntityManager;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.atomic.AtomicInteger;

/** Creates committed test data. */
@TestComponent
public class Fixtures {

    public static final String PASSWORD = "lozinka-123";
    public static final String SPECIALIZATION = "Protetika";

    private final EntityManager entityManager;
    private final TransactionTemplate transaction;
    private final JdbcTemplate jdbc;
    private final String passwordHash;
    private final AtomicInteger sequence = new AtomicInteger();

    Fixtures(EntityManager entityManager, TransactionTemplate transaction, JdbcTemplate jdbc,
             PasswordEncoder passwordEncoder) {
        this.entityManager = entityManager;
        this.transaction = transaction;
        this.jdbc = jdbc;
        this.passwordHash = passwordEncoder.encode(PASSWORD);
    }

    public void deleteEverything() {
        transaction.executeWithoutResult(tx -> {
            jdbc.execute("SET FOREIGN_KEY_CHECKS = 0");
            jdbc.queryForList("""
                    SELECT table_name FROM information_schema.tables
                    WHERE table_schema = DATABASE() AND table_name <> 'flyway_schema_history'""", String.class)
                    .forEach(table -> jdbc.update("DELETE FROM `" + table + "`"));
            jdbc.execute("SET FOREIGN_KEY_CHECKS = 1");
        });
    }

    public Patient patient() {
        int n = sequence.incrementAndGet();
        return save(Patient.builder().phone("06%08d".formatted(n)).password(passwordHash)
                .firstName("Pacijent").lastName("Broj" + n).email("pacijent" + n + "@example.com")
                .active(true).deleted(false).emailVerified(true).phoneVerified(true).build());
    }

    public Doctor doctor() {
        int n = sequence.incrementAndGet();
        return save(Doctor.builder().firstName("Doktor").lastName("Broj" + n).email("doktor" + n + "@example.com")
                .password(passwordHash).specialization(SPECIALIZATION).active(true).deleted(false).build());
    }

    /** Works Monday to Friday, 08:00-16:00, break 12:00-12:30. */
    public Doctor workingDoctor() {
        Doctor doctor = doctor();
        for (int day = 1; day <= 5; day++) {
            save(DoctorWorkingHours.builder().doctor(doctor).dayOfWeek(day)
                    .startTime(LocalTime.of(8, 0)).endTime(LocalTime.of(16, 0))
                    .breakStart(LocalTime.of(12, 0)).breakEnd(LocalTime.of(12, 30)).build());
        }
        return doctor;
    }

    public DentalService service(int minutes) {
        return save(DentalService.builder().name("Usluga " + minutes + " min").durationMinutes(minutes)
                .specialization(SPECIALIZATION).active(true).deleted(false).build());
    }

    public Appointment appointment(Patient patient, Doctor doctor, DentalService service, LocalDateTime start,
                                   AppointmentStatus status) {
        return save(Appointment.builder().patient(patient).doctor(doctor).service(service)
                .startDateTime(start).endDateTime(start.plusMinutes(service.getDurationMinutes()))
                .status(status).build());
    }

    public <T> T save(T entity) {
        return transaction.execute(tx -> {
            entityManager.persist(entity);
            return entity;
        });
    }

    public <T> T reload(Class<T> type, Object id) {
        return transaction.execute(tx -> entityManager.find(type, id));
    }
}
