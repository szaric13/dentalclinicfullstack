package com.dentalclinic.support;

import com.dentalclinic.identity.JwtUtil;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.staff.Doctor;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Whole application on real MySQL, called over HTTP with real access tokens.
 * Tests are deliberately not transactional: commits, locks and constraints behave as in production.
 */
@SpringBootTest(properties = { // background jobs run only when a test calls them
        "clinic.scheduling.completion-initial-delay=1d",
        "notification.initial-delay=1d",
        "notification.cleanup-initial-delay=1d"})
@AutoConfigureMockMvc
@Import({MySqlTestConfiguration.class, Fixtures.class})
public abstract class IntegrationTest {

    @Autowired protected MockMvc mvc;
    @Autowired protected Fixtures fixtures;
    @Autowired protected TestClock clock;
    @Autowired private JwtUtil jwt;
    @MockitoBean protected JavaMailSender mailSender;

    @BeforeEach
    void cleanDatabase() {
        fixtures.deleteEverything();
        clock.reset();
    }

    protected MockHttpServletRequestBuilder as(Patient patient, MockHttpServletRequestBuilder request) {
        return bearer(request, jwt.generateAccessToken(patient.getId(), "PATIENT", patient.getPhone()));
    }

    protected MockHttpServletRequestBuilder as(Doctor doctor, MockHttpServletRequestBuilder request) {
        return bearer(request, jwt.generateAccessToken(doctor.getId(), "DOCTOR", doctor.getEmail()));
    }

    protected MockHttpServletRequestBuilder asAdmin(Doctor admin, MockHttpServletRequestBuilder request) {
        return bearer(request, jwt.generateAccessToken(admin.getId(), "ADMIN", admin.getEmail()));
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    protected static MockHttpServletRequestBuilder bearer(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
}
