package com.dentalclinic.scheduling;

import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "notification.email.provider=log")
class ReminderWithoutEmailTest extends SchedulingTest {

    @Autowired private AppointmentReminderJob job;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void historyDoesNotClaimAReminderThatNobodyReceived() {
        appointment(MONDAY_9, AppointmentStatus.CONFIRMED);
        clock.setClinicTime(MONDAY_9.minusHours(12));
        job.remind();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM appointment_history", Integer.class)).isZero();
    }
}
