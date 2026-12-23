package com.dentalclinic.scheduling;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ReminderTest extends SchedulingTest {

    private static final LocalDateTime SUNDAY_10 = MONDAY.minusDays(1).atTime(10, 0);

    @Autowired private AppointmentReminderJob job;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void patientIsRemindedOnceOnTheDayBefore() throws Exception {
        Appointment a = appointment(MONDAY_9, AppointmentStatus.CONFIRMED);
        clock.setClinicTime(SUNDAY_10.minusMinutes(1));
        job.remind();
        assertThat(reminders()).isEmpty();

        clock.setClinicTime(SUNDAY_10);
        job.remind();
        job.remind();
        assertThat(reminders()).singleElement().satisfies(reminder -> {
            assertThat(reminder.get("recipient")).isEqualTo(patient.getEmail());
            assertThat((String) reminder.get("body")).contains("07.01.2030. u 09:00", doctor.getFullName(), checkup.getName());
            assertThat(reminder.get("expires_at")).hasToString("2030-01-07 08:00:00.0"); // the start, in UTC
        });
        mvc.perform(as(doctor, get("/api/doctor/appointments/" + a.getId() + "/history")))
                .andExpect(jsonPath("$[0].action").value("REMINDED"))
                .andExpect(jsonPath("$[0].actor").value("SYSTEM"));
        assertThat(reload(a).getStatus()).isEqualTo(AppointmentStatus.CONFIRMED);
    }

    @Test
    void onlyConfirmedAppointmentsOfTomorrowAreRemindedOf() {
        appointment(MONDAY_9, AppointmentStatus.SCHEDULED);
        appointment(MONDAY.atTime(10, 0), AppointmentStatus.CANCELLED);
        appointment(MONDAY.plusDays(1).atTime(0, 0), AppointmentStatus.CONFIRMED);
        Patient withoutEmail = fixtures.save(Patient.builder().phone("0651112223").password("").firstName("Bez")
                .lastName("Emaila").active(true).deleted(false).build());
        fixtures.appointment(withoutEmail, doctor, checkup, MONDAY.atTime(11, 0), AppointmentStatus.CONFIRMED);
        clock.setClinicTime(SUNDAY_10.plusHours(5));
        job.remind();
        assertThat(reminders()).isEmpty();
    }

    @Test
    void whoeverBooksForTomorrowNeedsNoReminder() throws Exception {
        clock.setClinicTime(SUNDAY_10.plusHours(1));
        mvc.perform(as(doctor, json(post("/api/doctor/appointments/manual"), """
                        {"serviceId":%d,"startDateTime":"%s","patientPhone":"0641112223","patientFirstName":"Vera",
                         "patientLastName":"Telefon","patientEmail":"vera@example.com"}"""
                        .formatted(checkup.getId(), MONDAY_9))))
                .andExpect(status().isCreated());
        job.remind();
        assertThat(reminders()).isEmpty();
    }

    @Test
    void movedAppointmentIsRemindedOfAgain() throws Exception {
        Appointment a = appointment(MONDAY.atTime(15, 0), AppointmentStatus.CONFIRMED);
        clock.setClinicTime(SUNDAY_10);
        job.remind();
        reschedule(patient, a, MONDAY.plusDays(2).atTime(9, 0)).andExpect(status().isOk());
        mvc.perform(as(doctor, put("/api/doctor/appointments/" + a.getId() + "/confirm"))).andExpect(status().isOk());
        clock.setClinicTime(SUNDAY_10.plusDays(2));
        job.remind();
        assertThat(reminders()).hasSize(2);
        assertThat((String) reminders().getLast().get("body")).contains("09.01.2030. u 09:00");
    }

    /** The free hosting stops the application when nobody visits the site. */
    @Test
    void missedReminderIsSentOnTheSameDayWhileItIsStillUseful() {
        appointment(MONDAY_9, AppointmentStatus.CONFIRMED);
        clock.setClinicTime(MONDAY.atTime(7, 1));
        job.remind();
        assertThat(reminders()).isEmpty();
        clock.setClinicTime(MONDAY.atTime(7, 0));
        job.remind();
        assertThat(reminders()).hasSize(1);
    }

    private List<Map<String, Object>> reminders() {
        return jdbc.queryForList("SELECT * FROM notifications WHERE subject LIKE 'Podsetnik%' ORDER BY id");
    }
}
