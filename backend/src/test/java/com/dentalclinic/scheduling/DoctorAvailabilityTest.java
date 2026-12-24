package com.dentalclinic.scheduling;

import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import com.dentalclinic.staff.Doctor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DoctorAvailabilityTest extends SchedulingTest {

    @Test
    void newHoursReplaceTheOldOnesForThatDay() throws Exception {
        setHours("{\"dayOfWeek\":1,\"startTime\":\"10:00\",\"endTime\":\"11:00\"}").andExpect(status().isOk());
        slots(checkup, MONDAY).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0]").value("2030-01-07T10:00:00"));
        mvc.perform(as(doctor, get("/api/doctor/working-hours")))
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].startTime").value("10:00:00"));
    }

    @Test
    void removedDayHasNoSlots() throws Exception {
        mvc.perform(as(doctor, delete("/api/doctor/working-hours/1"))).andExpect(status().isNoContent());
        slots(checkup, MONDAY).andExpect(jsonPath("$.length()").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"dayOfWeek\":7,\"startTime\":\"09:00\",\"endTime\":\"11:00\"}",
            "{\"dayOfWeek\":1,\"startTime\":\"07:00\",\"endTime\":\"11:00\"}",
            "{\"dayOfWeek\":6,\"startTime\":\"09:00\",\"endTime\":\"13:00\"}",
            "{\"dayOfWeek\":1,\"startTime\":\"11:00\",\"endTime\":\"09:00\"}",
            "{\"dayOfWeek\":1,\"startTime\":\"09:00\"}",
            "{\"dayOfWeek\":1,\"startTime\":\"09:00\",\"endTime\":\"15:00\",\"breakStart\":\"12:00\"}",
            "{\"dayOfWeek\":1,\"startTime\":\"09:00\",\"endTime\":\"15:00\",\"breakStart\":\"14:00\",\"breakEnd\":\"16:00\"}"})
    void invalidHoursAreRejected(String body) throws Exception {
        setHours(body).andExpect(status().isBadRequest());
    }

    @Test
    void timeOffBlocksOnlyThatDoctor() throws Exception {
        addTimeOff(doctor, "2030-01-07T00:00", "2030-01-08T00:00").andExpect(status().isCreated());
        book(patient, MONDAY_9).andExpect(status().isConflict());
        book(patient, fixtures.workingDoctor(), checkup, MONDAY_9).andExpect(status().isCreated());
    }

    @Test
    void timeOffOverBookedAppointmentsIsRefused() throws Exception {
        appointment(MONDAY_9, AppointmentStatus.CONFIRMED);
        addTimeOff(doctor, "2030-01-07T00:00", "2030-01-08T00:00").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TIME_OFF_HAS_APPOINTMENTS"));
    }

    @Test
    void doctorCannotRemoveAnotherDoctorsTimeOff() throws Exception {
        String created = addTimeOff(doctor, "2030-01-07T00:00", "2030-01-08T00:00")
                .andReturn().getResponse().getContentAsString();
        String url = "/api/doctor/time-off/" + com.jayway.jsonpath.JsonPath.read(created, "$.id");
        mvc.perform(as(fixtures.doctor(), delete(url))).andExpect(status().isNotFound());
        mvc.perform(as(doctor, delete(url))).andExpect(status().isNoContent());
        slots(checkup, MONDAY).andExpect(jsonPath("$[0]").value("2030-01-07T08:00:00"));
    }

    @Test
    void clinicClosureBlocksEveryDoctorAndIsReservedForAdmins() throws Exception {
        String holiday = "{\"start\":\"2030-01-07T00:00\",\"end\":\"2030-01-08T00:00\",\"reason\":\"Božić\"}";
        mvc.perform(as(doctor, json(post("/api/admin/closures"), holiday))).andExpect(status().isForbidden());
        mvc.perform(asAdmin(doctor, json(post("/api/admin/closures"), holiday))).andExpect(status().isCreated());
        slots(checkup, MONDAY).andExpect(jsonPath("$.length()").value(0));
        book(patient, fixtures.workingDoctor(), checkup, MONDAY_9).andExpect(status().isConflict());
    }

    private ResultActions setHours(String body) throws Exception {
        return mvc.perform(as(doctor, json(put("/api/doctor/working-hours"), body)));
    }

    private ResultActions addTimeOff(Doctor who, String start, String end) throws Exception {
        return mvc.perform(as(who, json(post("/api/doctor/time-off"),
                "{\"start\":\"%s\",\"end\":\"%s\"}".formatted(start, end))));
    }
}
