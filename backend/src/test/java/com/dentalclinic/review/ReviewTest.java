package com.dentalclinic.review;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.scheduling.Appointment;
import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReviewTest extends IntegrationTest {

    private Patient patient;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        patient = fixtures.patient();
        doctor = fixtures.doctor();
    }

    @Test
    void completedVisitCanBeReviewedOnce() throws Exception {
        Appointment visit = visit(AppointmentStatus.COMPLETED);
        review(patient, doctor, visit, 4).andExpect(status().isCreated()).andExpect(jsonPath("$.rating").value(4));
        review(patient, doctor, visit, 5).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_ALREADY_EXISTS"));
        mvc.perform(get(url(doctor) + "/average")).andExpect(content().string("4.0"));
    }

    @Test
    void patientSeesWhichOwnVisitsAreReviewed() throws Exception {
        Appointment visit = visit(AppointmentStatus.COMPLETED);
        mvc.perform(as(patient, get("/api/patient/reviewed-appointments"))).andExpect(content().json("[]"));
        review(patient, doctor, visit, 5).andExpect(status().isCreated());
        mvc.perform(as(patient, get("/api/patient/reviewed-appointments")))
                .andExpect(content().json("[" + visit.getId() + "]"));
        mvc.perform(as(fixtures.patient(), get("/api/patient/reviewed-appointments"))).andExpect(content().json("[]"));
    }

    @Test
    void publicReviewsDoNotIdentifyThePatient() throws Exception {
        review(patient, doctor, visit(AppointmentStatus.COMPLETED), 5).andExpect(status().isCreated());
        String body = mvc.perform(get(url(doctor))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("patient", patient.getPhone(), patient.getEmail(), "password");
    }

    @Test
    void upcomingVisitCannotBeReviewed() throws Exception {
        review(patient, doctor, visit(AppointmentStatus.CONFIRMED), 5).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_VISIT_NOT_COMPLETED"));
    }

    @Test
    void someoneElsesVisitCannotBeReviewed() throws Exception {
        review(fixtures.patient(), doctor, visit(AppointmentStatus.COMPLETED), 1).andExpect(status().isNotFound());
    }

    @Test
    void reviewMustConcernTheDoctorWhoWasVisited() throws Exception {
        review(patient, fixtures.doctor(), visit(AppointmentStatus.COMPLETED), 1).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REVIEW_WRONG_DOCTOR"));
    }

    @Test
    void ratingIsLimitedToFiveStars() throws Exception {
        review(patient, doctor, visit(AppointmentStatus.COMPLETED), 99).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.rating").exists());
    }

    @Test
    void anonymousCannotReview() throws Exception {
        mvc.perform(json(post(url(doctor)), "{}")).andExpect(status().isUnauthorized());
    }

    private Appointment visit(AppointmentStatus status) {
        return fixtures.appointment(patient, doctor, fixtures.service(30), LocalDateTime.of(2026, 1, 5, 9, 0), status);
    }

    private ResultActions review(Patient author, Doctor about, Appointment visit, int rating) throws Exception {
        return mvc.perform(as(author, json(post(url(about)),
                "{\"appointmentId\":%d,\"rating\":%d}".formatted(visit.getId(), rating))));
    }

    private static String url(Doctor doctor) {
        return "/api/reviews/doctors/" + doctor.getId();
    }
}
