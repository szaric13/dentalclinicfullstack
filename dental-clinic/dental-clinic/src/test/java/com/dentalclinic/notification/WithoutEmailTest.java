package com.dentalclinic.notification;

import com.dentalclinic.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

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
    void registrationIsSwitchedOff() throws Exception {
        mvc.perform(get("/api/auth/patient/registration")).andExpect(jsonPath("$.available").value(false));
        mvc.perform(json(post("/api/auth/patient/register"), """
                {"phone":"0641112223","password":"lozinka123","firstName":"A","lastName":"B","email":"a@b.rs"}"""))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("REGISTRATION_UNAVAILABLE"));
    }
}
