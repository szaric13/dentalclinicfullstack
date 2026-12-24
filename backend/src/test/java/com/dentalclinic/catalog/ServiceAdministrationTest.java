package com.dentalclinic.catalog;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.support.IntegrationTest;
import com.dentalclinic.support.TestClock;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ServiceAdministrationTest extends IntegrationTest {

    private static final String SERVICES = "/api/admin/services";

    @Test
    void newServiceCanBeBookedOnceADoctorCoversItsArea() throws Exception {
        Doctor doctor = fixtures.workingDoctor();
        Patient patient = fixtures.patient();
        LocalDateTime monday = TestClock.START.plusDays(3);
        int id = create(doctor, service("Ugradnja implanta", 60, "60000", "Implantologija", true));

        mvc.perform(get("/api/public/services"))
                .andExpect(jsonPath("$[0].name").value("Ugradnja implanta"))
                .andExpect(jsonPath("$[0].description").doesNotExist())
                .andExpect(jsonPath("$[0].price").value(60000));
        String booking = "{\"doctorId\":%d,\"serviceId\":%d,\"startDateTime\":\"%s\"}".formatted(doctor.getId(), id, monday);
        mvc.perform(as(patient, json(post("/api/patient/appointments"), booking)))
                .andExpect(jsonPath("$.code").value("SERVICE_NOT_OFFERED"));

        mvc.perform(asAdmin(doctor, json(put("/api/admin/doctors/" + doctor.getId() + "/specialization"),
                        "{\"specialization\":\"Protetika,Implantologija\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specialization").value("Protetika,Implantologija"));
        mvc.perform(as(patient, json(post("/api/patient/appointments"), booking))).andExpect(status().isCreated());
    }

    @Test
    void changesApplyToNewBookingsOnly() throws Exception {
        Doctor doctor = fixtures.workingDoctor();
        Patient patient = fixtures.patient();
        DentalService service = fixtures.service(30);
        LocalDateTime start = TestClock.START.plusDays(3);
        fixtures.appointment(patient, doctor, service, start, AppointmentStatus.CONFIRMED);

        mvc.perform(asAdmin(doctor, json(put(SERVICES + "/" + service.getId()), service("Duži pregled", 90, null, "Protetika", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationMinutes").value(90))
                .andExpect(jsonPath("$.price").doesNotExist());
        mvc.perform(as(patient, get("/api/patient/appointments")))
                .andExpect(jsonPath("$[0].end").value(start.plusMinutes(30) + ":00"));
    }

    @Test
    void switchedOffServiceIsShownOnlyToTheAdministrator() throws Exception {
        Doctor admin = fixtures.doctor();
        int id = create(admin, service("Pregled", 30, null, "Protetika", true));
        mvc.perform(asAdmin(admin, json(put(SERVICES + "/" + id), service("Pregled", 30, null, "Protetika", false))))
                .andExpect(jsonPath("$.active").value(false));
        mvc.perform(get("/api/public/services")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(asAdmin(admin, get(SERVICES))).andExpect(jsonPath("$[*].id").value(hasItem(id)));
        mvc.perform(asAdmin(admin, get("/api/admin/audit-log")))
                .andExpect(jsonPath("$[0].action").value("SERVICE_CHANGED"))
                .andExpect(jsonPath("$[0].detail").value("service " + id))
                .andExpect(jsonPath("$[1].action").value("SERVICE_CREATED"));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "null", value = {
            "' ', 30, 2000, Protetika, name",
            "Pregled, 0, 2000, Protetika, durationMinutes",
            "Pregled, 481, 2000, Protetika, durationMinutes",
            "Pregled, 30, -1, Protetika, price",
            "Pregled, 30, 10.5, Protetika, price",
            "Pregled, 30, null, ' ', specialization"})
    void wrongValuesAreRefused(String name, int minutes, String price, String area, String field) throws Exception {
        mvc.perform(asAdmin(fixtures.doctor(), json(post(SERVICES), service(name, minutes, price, area, true))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors." + field).exists());
    }

    @Test
    void onlyAdministratorsChangeServices() throws Exception {
        String body = service("Pregled", 30, null, "Protetika", true);
        mvc.perform(json(post(SERVICES), body)).andExpect(status().isUnauthorized());
        mvc.perform(as(fixtures.patient(), json(post(SERVICES), body))).andExpect(status().isForbidden());
        mvc.perform(as(fixtures.doctor(), json(post(SERVICES), body))).andExpect(status().isForbidden());
        mvc.perform(asAdmin(fixtures.doctor(), json(put(SERVICES + "/999"), body))).andExpect(status().isNotFound());
    }

    private int create(Doctor admin, String body) throws Exception {
        return JsonPath.read(mvc.perform(asAdmin(admin, json(post(SERVICES), body))).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static String service(String name, int minutes, String price, String area, boolean active) {
        return "{\"name\":\"%s\",\"durationMinutes\":%d,\"price\":%s,\"specialization\":\"%s\",\"active\":%s}"
                .formatted(name, minutes, price, area, active);
    }
}
