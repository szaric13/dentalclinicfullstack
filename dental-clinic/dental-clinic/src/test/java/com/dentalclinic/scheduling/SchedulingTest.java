package com.dentalclinic.scheduling;

import com.dentalclinic.catalog.DentalService;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** A doctor working Mon-Fri 08:00-16:00 with a break at 12:00; the test clock stands at Friday 10:00. */
abstract class SchedulingTest extends IntegrationTest {

    static final LocalDate MONDAY = LocalDate.of(2030, 1, 7);
    static final LocalDateTime MONDAY_9 = MONDAY.atTime(9, 0);

    Patient patient;
    Doctor doctor;
    DentalService checkup;

    @BeforeEach
    void createClinic() {
        patient = fixtures.patient();
        doctor = fixtures.workingDoctor();
        checkup = fixtures.service(30);
    }

    Appointment appointment(LocalDateTime start, AppointmentStatus status) {
        return fixtures.appointment(patient, doctor, checkup, start, status);
    }

    Appointment reload(Appointment appointment) {
        return fixtures.reload(Appointment.class, appointment.getId());
    }

    ResultActions book(Patient who, LocalDateTime start) throws Exception {
        return book(who, doctor, checkup, start);
    }

    ResultActions book(Patient who, Doctor with, DentalService service, LocalDateTime start) throws Exception {
        return mvc.perform(as(who, json(post("/api/patient/appointments"),
                "{\"doctorId\":%d,\"serviceId\":%d,\"startDateTime\":\"%s\"}"
                        .formatted(with.getId(), service.getId(), start))));
    }

    ResultActions reschedule(Patient who, Appointment appointment, LocalDateTime start) throws Exception {
        return mvc.perform(as(who, json(put("/api/patient/appointments/" + appointment.getId() + "/reschedule"),
                "{\"newStartDateTime\":\"%s\"}".formatted(start))));
    }

    ResultActions slots(DentalService service, LocalDate date) throws Exception {
        return mvc.perform(as(patient, get("/api/patient/available-slots")
                .param("doctorId", doctor.getId().toString())
                .param("serviceId", service.getId().toString())
                .param("date", date.toString())));
    }
}
