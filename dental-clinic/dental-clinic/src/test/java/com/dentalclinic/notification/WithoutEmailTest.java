package com.dentalclinic.notification;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Until a provider is configured, the site must say so instead of waiting for messages that never come. */
@TestPropertySource(properties = "notification.email.provider=log")
class WithoutEmailTest extends IntegrationTest {

    @Test
    void contactFormIsSwitchedOff() throws Exception {
        mvc.perform(get("/api/public/contact")).andExpect(jsonPath("$.available").value(false));
        mvc.perform(json(post("/api/public/contact"), """
                {"name":"Mira","email":"mira@test.local","message":"Zdravo","consent":true}"""))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("CONTACT_UNAVAILABLE"));
    }

    @Test
    void accountIsOpenWithoutACode() throws Exception {
        mvc.perform(get("/api/auth/patient/registration")).andExpect(jsonPath("$.codeRequired").value(false));
        register("0641112223", "a@b.rs").andExpect(status().isCreated()).andExpect(jsonPath("$.codeRequired").value(false));
        mvc.perform(json(post("/api/auth/patient/login"), "{\"phone\":\"0641112223\",\"password\":\"lozinka123\"}"))
                .andExpect(status().isOk());
        // Nobody can take it over by registering again.
        register("0641112223", "c@d.rs").andExpect(jsonPath("$.code").value("PHONE_TAKEN"));
        register("0641112224", "a@b.rs").andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    void recordsOfTheClinicStayClosed() throws Exception {
        fixtures.save(Patient.builder().phone("0650001112").email("petar@example.com").password("").firstName("Petar")
                .lastName("P").active(true).deleted(false).build());
        register("0650001112", "petar@example.com").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("EMAIL_UNAVAILABLE"));
        mvc.perform(json(post("/api/auth/patient/forgot-password"), "{\"email\":\"petar@example.com\"}"))
                .andExpect(status().isServiceUnavailable());
    }

    private ResultActions register(String phone, String email) throws Exception {
        return mvc.perform(json(post("/api/auth/patient/register"),
                "{\"phone\":\"%s\",\"password\":\"lozinka123\",\"firstName\":\"A\",\"lastName\":\"B\",\"email\":\"%s\"}"
                        .formatted(phone, email)));
    }
}
