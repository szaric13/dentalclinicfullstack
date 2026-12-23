package com.dentalclinic.shared;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiContractTest extends IntegrationTest {

    @Test
    void missingTokenIs401WithProblemBody() throws Exception {
        mvc.perform(get("/api/patient/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void garbageTokenIs401() throws Exception {
        mvc.perform(bearer(get("/api/patient/profile"), "not.a.token")).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongRoleIs403InBothDirections() throws Exception {
        mvc.perform(as(fixtures.patient(), get("/api/doctor/appointments")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        mvc.perform(as(fixtures.doctor(), get("/api/patient/appointments"))).andExpect(status().isForbidden());
    }

    @Test
    void unknownApiPathIsClosedEvenWhenLoggedIn() throws Exception {
        mvc.perform(as(fixtures.patient(), get("/api/something-new"))).andExpect(status().isForbidden());
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }

    @Test
    void validationErrorsNameTheFields() throws Exception {
        Patient patient = fixtures.patient();
        mvc.perform(as(patient, json(post("/api/patient/appointments"), "{}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.doctorId").exists());
    }

    @Test
    void malformedJsonIs400NotServerError() throws Exception {
        mvc.perform(as(fixtures.patient(), json(post("/api/patient/appointments"), "{oops")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void clientSideRoutesAreAnsweredWithTheFrontendAtAnyDepth() throws Exception {
        for (String route : new String[]{"/login", "/patient/dashboard", "/services/specialty/protetika"}) {
            mvc.perform(get(route)).andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("spa")));
        }
        mvc.perform(get("/assets/missing.js")).andExpect(status().isNotFound());
        mvc.perform(get("/")).andExpect(forwardedUrl("index.html"));
    }

    @Test
    void hashedFilesAreCachedForGoodButPagesAreNot() throws Exception {
        mvc.perform(get("/assets/app-1a2b3c.js")).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("immutable")));
        mvc.perform(get("/usluge")).andExpect(header().string("Cache-Control", "no-cache"));
        mvc.perform(get("/api/public/services")).andExpect(header().string("Cache-Control", containsString("no-store")));
    }

    @Test
    void contactFormIsSwitchedOffWithoutAnEmailProvider() throws Exception {
        mvc.perform(get("/api/public/contact")).andExpect(jsonPath("$.available").value(false));
        mvc.perform(json(post("/api/public/contact"), """
                {"name":"Mira","email":"mira@test.local","message":"Zdravo","consent":true}"""))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("CONTACT_UNAVAILABLE"));
    }

    @Test
    void healthProbesArePublicAndRevealNoDetails() throws Exception {
        for (String probe : new String[]{"/actuator/health/liveness", "/actuator/health/readiness"}) {
            mvc.perform(get(probe)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"))
                    .andExpect(jsonPath("$.components").doesNotExist());
        }
    }

    @Test
    void apiDocumentationIsOffUnlessEnabled() throws Exception {
        // Falls through to the frontend, like any path the server does not know.
        mvc.perform(get("/v3/api-docs")).andExpect(content().string(not(containsString("\"openapi\""))));
    }
}
