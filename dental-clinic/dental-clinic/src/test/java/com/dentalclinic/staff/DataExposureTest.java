package com.dentalclinic.staff;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Regression tests for responses that used to serialise whole entities. */
class DataExposureTest extends IntegrationTest {

    @Test
    void publicDoctorListHasNoCredentials() throws Exception {
        fixtures.doctor();
        String body = mvc.perform(get("/api/public/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("password", "$2a$", "deleted");
    }

    @Test
    void patientProfileHasNoSecrets() throws Exception {
        Patient patient = fixtures.patient();
        String body = mvc.perform(as(patient, get("/api/patient/profile")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value(patient.getPhone()))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("password", "Code", "Token");
    }

    @Test
    void doctorSeesOwnProfile() throws Exception {
        Doctor doctor = fixtures.doctor();
        mvc.perform(as(doctor, get("/api/doctor/profile")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(doctor.getEmail()))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void retiredServicesAreNotListed() throws Exception {
        fixtures.service(30);
        fixtures.save(com.dentalclinic.catalog.DentalService.builder().name("Staro").durationMinutes(30)
                .active(false).deleted(false).build());
        mvc.perform(get("/api/public/services")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
}
