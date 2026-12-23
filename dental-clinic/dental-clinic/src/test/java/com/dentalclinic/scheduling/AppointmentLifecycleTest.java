package com.dentalclinic.scheduling;

import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import com.dentalclinic.support.TestClock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AppointmentLifecycleTest extends SchedulingTest {

    @Autowired private AppointmentCompletionJob completionJob;

    // --- cancellation

    @Test
    void patientCanCancelUntilExactly24HoursBefore() throws Exception {
        Appointment a = appointment(MONDAY_9, AppointmentStatus.CONFIRMED);
        clock.setClinicTime(MONDAY_9.minusHours(24).plusSeconds(1));
        cancelByPatient(a).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOTICE_TOO_SHORT"));
        clock.setClinicTime(MONDAY_9.minusHours(24));
        cancelByPatient(a).andExpect(status().isNoContent());
        assertThat(reload(a).getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
    }

    /** Clocks go forward on Sunday 2030-03-31, so that day has only 23 hours. */
    @Test
    void noticeIsMeasuredInRealHoursAcrossAClockChange() throws Exception {
        LocalDateTime monday = LocalDateTime.of(2030, 4, 1, 1, 0);
        Appointment a = appointment(monday, AppointmentStatus.CONFIRMED);
        clock.setClinicTime(LocalDateTime.of(2030, 3, 31, 1, 0)); // 24 h on the wall, 23 h in reality
        cancelByPatient(a).andExpect(status().isConflict());
        clock.setClinicTime(LocalDateTime.of(2030, 3, 31, 0, 0));
        cancelByPatient(a).andExpect(status().isNoContent());
    }

    @Test
    void nowIsClinicTimeEvenThoughTheServerRunsInUtc() throws Exception {
        clock.setClinicTime(MONDAY.atTime(9, 15)); // 08:15 UTC
        slots(checkup, MONDAY).andExpect(jsonPath("$[0]").value("2030-01-07T09:30:00"));
        assertThat(java.time.ZoneId.systemDefault()).isNotEqualTo(TestClock.CLINIC_ZONE);
    }

    @Test
    void doctorCanCancelOnShortNoticeButNotAfterTheStart() throws Exception {
        Appointment a = appointment(MONDAY_9, AppointmentStatus.CONFIRMED);
        clock.setClinicTime(MONDAY_9.plusMinutes(1));
        cancelByDoctor(a).andExpect(status().isConflict());
        clock.setClinicTime(MONDAY_9.minusMinutes(10));
        cancelByDoctor(a).andExpect(status().isNoContent());
        mvc.perform(as(patient, get("/api/patient/appointments")))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$[0].cancellationReason").value("Bolest"));
    }

    @ParameterizedTest
    @EnumSource(value = AppointmentStatus.class, names = {"CANCELLED", "COMPLETED", "NO_SHOW"})
    void closedAppointmentCannotBeCancelledMovedOrConfirmed(AppointmentStatus closed) throws Exception {
        Appointment a = appointment(MONDAY_9, closed);
        cancelByPatient(a).andExpect(status().isConflict());
        cancelByDoctor(a).andExpect(status().isConflict());
        reschedule(patient, a, MONDAY.plusDays(1).atTime(9, 0)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("APPOINTMENT_NOT_ACTIVE"));
        confirm(a).andExpect(status().isConflict());
        assertThat(reload(a).getStatus()).isEqualTo(closed);
    }

    // --- rescheduling

    @Test
    void movedAppointmentNeedsANewConfirmationAndFreesTheOldSlot() throws Exception {
        Appointment a = appointment(MONDAY_9, AppointmentStatus.CONFIRMED);
        reschedule(patient, a, MONDAY.atTime(10, 0)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.end").value("2030-01-07T10:30:00"));
        book(fixtures.patient(), MONDAY_9).andExpect(status().isCreated());
    }

    @Test
    void appointmentMayMoveIntoTimeItOccupiesItself() throws Exception {
        Appointment a = fixtures.appointment(patient, doctor, fixtures.service(60), MONDAY_9, AppointmentStatus.SCHEDULED);
        reschedule(patient, a, MONDAY_9.plusMinutes(30)).andExpect(status().isOk());
    }

    @Test
    void appointmentCannotMoveToAnImpossibleTime() throws Exception {
        Appointment a = appointment(MONDAY_9, AppointmentStatus.SCHEDULED);
        fixtures.appointment(fixtures.patient(), doctor, checkup, MONDAY.atTime(11, 0), AppointmentStatus.CONFIRMED);
        for (String start : new String[]{"1999-01-03T03:17", "2030-01-13T09:00", "2030-01-07T11:00"}) {
            reschedule(patient, a, LocalDateTime.parse(start)).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("SLOT_UNAVAILABLE"));
        }
        assertThat(reload(a).getStartDateTime()).isEqualTo(MONDAY_9);
    }

    @Test
    void reschedulingFollowsTheSameNoticeAsCancelling() throws Exception {
        Appointment a = appointment(MONDAY_9, AppointmentStatus.SCHEDULED);
        clock.setClinicTime(MONDAY_9.minusHours(2));
        reschedule(patient, a, MONDAY.plusDays(2).atTime(9, 0)).andExpect(jsonPath("$.code").value("NOTICE_TOO_SHORT"));
    }

    // --- confirmation, completion, no-show

    @Test
    void confirmingTwiceOrAfterTheStartIsRejected() throws Exception {
        Appointment a = appointment(MONDAY_9, AppointmentStatus.SCHEDULED);
        confirm(a).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        confirm(a).andExpect(status().isConflict());
        Appointment late = appointment(MONDAY.atTime(10, 0), AppointmentStatus.SCHEDULED);
        clock.setClinicTime(MONDAY.atTime(10, 0));
        confirm(late).andExpect(jsonPath("$.code").value("APPOINTMENT_IN_PAST"));
    }

    @Test
    void finishedAppointmentsAreCompletedAndCanBeCorrectedToNoShow() throws Exception {
        Appointment finished = appointment(MONDAY_9, AppointmentStatus.CONFIRMED);
        Appointment upcoming = appointment(MONDAY.atTime(10, 0), AppointmentStatus.CONFIRMED);
        clock.setClinicTime(MONDAY.atTime(9, 30));
        completionJob.completeFinished();
        assertThat(reload(finished).getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
        assertThat(reload(upcoming).getStatus()).isEqualTo(AppointmentStatus.CONFIRMED);

        noShow(upcoming).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("APPOINTMENT_NOT_STARTED"));
        noShow(finished).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("NO_SHOW"));
    }

    // --- history and access

    @Test
    void historyRecordsWhoDidWhat() throws Exception {
        book(patient, MONDAY_9).andExpect(status().isCreated());
        Appointment a = onlyAppointment();
        confirm(a);
        reschedule(patient, a, MONDAY.atTime(11, 0));
        cancelByDoctor(a);

        mvc.perform(as(patient, get("/api/patient/appointments/" + a.getId() + "/history")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].action").value("BOOKED"))
                .andExpect(jsonPath("$[0].actor").value("PATIENT"))
                .andExpect(jsonPath("$[0].occurredAt").value("2030-01-04T09:00:00Z"))
                .andExpect(jsonPath("$[1].action").value("CONFIRMED"))
                .andExpect(jsonPath("$[1].actor").value("DOCTOR"))
                .andExpect(jsonPath("$[2].previousStart").value("2030-01-07T09:00:00"))
                .andExpect(jsonPath("$[2].fromStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$[2].toStatus").value("SCHEDULED"))
                .andExpect(jsonPath("$[3].reason").value("Bolest"));
    }

    @Test
    void rejectedChangeLeavesNoHistory() throws Exception {
        Appointment a = appointment(MONDAY_9, AppointmentStatus.CANCELLED);
        cancelByPatient(a).andExpect(status().isConflict());
        mvc.perform(as(doctor, get("/api/doctor/appointments/" + a.getId() + "/history")))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void someoneElsesAppointmentLooksMissing() throws Exception {
        Appointment a = appointment(MONDAY_9, AppointmentStatus.SCHEDULED);
        String patientUrl = "/api/patient/appointments/" + a.getId();
        String doctorUrl = "/api/doctor/appointments/" + a.getId();
        var stranger = fixtures.patient();
        var otherDoctor = fixtures.doctor();
        mvc.perform(as(stranger, delete(patientUrl))).andExpect(status().isNotFound());
        mvc.perform(as(stranger, get(patientUrl + "/history"))).andExpect(status().isNotFound());
        reschedule(stranger, a, MONDAY.atTime(10, 0)).andExpect(status().isNotFound());
        mvc.perform(as(otherDoctor, put(doctorUrl + "/confirm"))).andExpect(status().isNotFound());
        mvc.perform(as(otherDoctor, delete(doctorUrl))).andExpect(status().isNotFound());
        assertThat(reload(a).getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);
    }

    private Appointment onlyAppointment() throws Exception {
        String body = mvc.perform(as(patient, get("/api/patient/appointments")))
                .andReturn().getResponse().getContentAsString();
        Number id = com.jayway.jsonpath.JsonPath.read(body, "$[0].id");
        return fixtures.reload(Appointment.class, id.longValue());
    }

    private ResultActions cancelByPatient(Appointment a) throws Exception {
        return mvc.perform(as(patient, delete("/api/patient/appointments/" + a.getId())));
    }

    private ResultActions cancelByDoctor(Appointment a) throws Exception {
        return mvc.perform(as(doctor, json(delete("/api/doctor/appointments/" + a.getId()), "{\"reason\":\"Bolest\"}")));
    }

    private ResultActions confirm(Appointment a) throws Exception {
        return mvc.perform(as(doctor, put("/api/doctor/appointments/" + a.getId() + "/confirm")));
    }

    private ResultActions noShow(Appointment a) throws Exception {
        return mvc.perform(as(doctor, put("/api/doctor/appointments/" + a.getId() + "/no-show")));
    }
}
