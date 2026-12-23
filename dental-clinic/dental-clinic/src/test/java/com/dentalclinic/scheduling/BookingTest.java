package com.dentalclinic.scheduling;

import com.dentalclinic.catalog.DentalService;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.patient.PatientRepository;
import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import com.dentalclinic.staff.Doctor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BookingTest extends SchedulingTest {

    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private PatientRepository patients;

    @Test
    void bookedSlotDisappearsFromTheOffer() throws Exception {
        slots(checkup, MONDAY).andExpect(jsonPath("$", hasItem("2030-01-07T09:00:00")));
        book(patient, MONDAY_9).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.end").value("2030-01-07T09:30:00"));
        slots(checkup, MONDAY).andExpect(jsonPath("$", not(hasItem("2030-01-07T09:00:00"))));
    }

    @Test
    void confirmedAppointmentStillBlocksItsSlot() throws Exception {
        appointment(MONDAY_9, AppointmentStatus.CONFIRMED);
        book(fixtures.patient(), MONDAY_9).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SLOT_UNAVAILABLE"));
    }

    @Test
    void cancelledAppointmentFreesItsSlot() throws Exception {
        appointment(MONDAY_9, AppointmentStatus.CANCELLED);
        book(fixtures.patient(), MONDAY_9).andExpect(status().isCreated());
    }

    @Test
    void partialOverlapIsRejected() throws Exception {
        fixtures.appointment(patient, doctor, fixtures.service(60), MONDAY_9, AppointmentStatus.SCHEDULED);
        book(fixtures.patient(), MONDAY_9.plusMinutes(30)).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @CsvSource({
            "2030-01-04T09:30, in the past",
            "2030-01-06T09:00, Sunday",
            "2030-01-07T07:30, before opening",
            "2030-01-07T16:00, after closing",
            "2030-01-07T12:00, during the break",
            "2030-01-07T09:17, off the grid"})
    void impossibleTimesAreRejected(LocalDateTime start, String why) throws Exception {
        book(patient, start).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SLOT_UNAVAILABLE"));
    }

    @Test
    void patientMayHaveOneActiveAppointmentPerDay() throws Exception {
        appointment(MONDAY_9, AppointmentStatus.CONFIRMED);
        book(patient, MONDAY.atTime(14, 0)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PATIENT_ALREADY_BOOKED"));
        book(patient, MONDAY.plusDays(1).atTime(14, 0)).andExpect(status().isCreated());
    }

    @Test
    void doctorMustOfferTheService() throws Exception {
        DentalService surgery = fixtures.save(DentalService.builder().name("Vađenje").durationMinutes(30)
                .specialization("Hirurgija").active(true).deleted(false).build());
        book(patient, doctor, surgery, MONDAY_9).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SERVICE_NOT_OFFERED"));
    }

    @Test
    void alternativeDatesSkipDaysWithoutRoom() throws Exception {
        mvc.perform(as(patient, get("/api/patient/alternative-dates")
                        .param("doctorId", doctor.getId().toString())
                        .param("serviceId", checkup.getId().toString())
                        .param("fromDate", "2030-01-04")))
                .andExpect(jsonPath("$[0]").value("2030-01-07"))
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void manualBookingIsConfirmedAndDoesNotCreateAUsableAccount() throws Exception {
        bookManually(doctor, "0641112223").andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.patientName").value("Petar Petrović"));

        mvc.perform(json(post("/api/auth/patient/login"), "{\"phone\":\"0641112223\",\"password\":\"temp123\"}"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void manualBookingReusesAnExistingPatient() throws Exception {
        Patient known = fixtures.patient();
        bookManually(doctor, known.getPhone()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientName").value(known.getFullName()));
        assertThat(passwordEncoder.matches(com.dentalclinic.support.Fixtures.PASSWORD,
                fixtures.reload(Patient.class, known.getId()).getPassword())).isTrue();
    }

    @Test
    void addressGivenOnThePhoneIsWrittenDown() throws Exception {
        bookManually(doctor, "0641112223", MONDAY_9, "petar@example.com").andExpect(status().isCreated());
        assertThat(patientBy("0641112223").getEmail()).isEqualTo("petar@example.com");
        // Somebody else's address is refused, and a patient with an account keeps their own.
        bookManually(doctor, "0641112224", MONDAY_9.plusHours(1), "PETAR@example.com").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
        Patient known = fixtures.patient();
        bookManually(doctor, known.getPhone(), MONDAY_9.plusHours(1), "druga@example.com").andExpect(status().isCreated());
        assertThat(patientBy(known.getPhone()).getEmail()).isEqualTo(known.getEmail());
    }

    /** A stranger who typed the number into the registration form must not see what the clinic books for it. */
    @Test
    void bookingEndsAnUnfinishedRegistrationWithTheSameNumber() throws Exception {
        mvc.perform(json(post("/api/auth/patient/register"), """
                {"phone":"0641112223","password":"lozinka-stranca","firstName":"S","lastName":"S",
                 "email":"stranac@example.com"}""")).andExpect(status().isCreated());
        bookManually(doctor, "0641112223").andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientName").value("Petar Petrović"));
        Patient patient = patientBy("0641112223");
        assertThat(patient.getEmail()).isNull();
        assertThat(patient.getPassword()).isEmpty();
        mvc.perform(json(post("/api/auth/patient/resend-code"),
                "{\"phone\":\"0641112223\",\"password\":\"lozinka-stranca\"}")).andExpect(status().isUnauthorized());
    }

    @Test
    void manualBookingIsValidated() throws Exception {
        mvc.perform(as(doctor, json(post("/api/doctor/appointments/manual"), "{\"patientPhone\":\"abc\"}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.patientPhone").exists())
                .andExpect(jsonPath("$.errors.serviceId").exists());
    }

    private org.springframework.test.web.servlet.ResultActions bookManually(Doctor by, String phone) throws Exception {
        return bookManually(by, phone, MONDAY_9, "");
    }

    private org.springframework.test.web.servlet.ResultActions bookManually(Doctor by, String phone, LocalDateTime start,
                                                                            String email) throws Exception {
        return mvc.perform(as(by, json(post("/api/doctor/appointments/manual"), """
                {"serviceId":%d,"startDateTime":"%s","patientPhone":"%s","patientEmail":"%s",
                 "patientFirstName":"Petar","patientLastName":"Petrović"}"""
                .formatted(checkup.getId(), start, phone, email))));
    }

    private Patient patientBy(String phone) {
        return patients.findByPhone(phone).orElseThrow();
    }
}
