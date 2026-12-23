package com.dentalclinic.scheduling;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import com.dentalclinic.staff.Doctor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DoctorPatientTest extends SchedulingTest {

    private static final String PATIENTS = "/api/doctor/patients";

    @Autowired private JdbcTemplate jdbc;
    private Patient walkIn;

    @BeforeEach
    void createWalkIn() {
        walkIn = save("0651112223", null, true);
        fixtures.appointment(walkIn, doctor, checkup, MONDAY_9, AppointmentStatus.CONFIRMED);
    }

    @Test
    void doctorAddsAnEmailWithoutBooking() throws Exception {
        change(doctor, walkIn, "0651112223", "Vera", "vera@example.com").andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("vera@example.com"))
                .andExpect(jsonPath("$.hasAccount").value(false))
                .andExpect(jsonPath("$.password").doesNotExist());
        mvc.perform(as(doctor, get("/api/doctor/appointments")))
                .andExpect(jsonPath("$[0].patientName").value("Vera Pacijent"));
        assertThat(jdbc.queryForObject("SELECT detail FROM audit_log WHERE action = 'PATIENT_CHANGED'", String.class))
                .isEqualTo("patient " + walkIn.getId());

        change(doctor, walkIn, "0651112223", "Vera", " ").andExpect(jsonPath("$.email").doesNotExist());
    }

    /** Otherwise whoever received a link by mistake could still open the account. */
    @Test
    void linkSentToTheWrongAddressStopsWorking() throws Exception {
        change(doctor, walkIn, "0651112223", "Vera", "pogresna@example.com").andExpect(status().isOk());
        String token = requestLink("pogresna@example.com");
        change(doctor, walkIn, "0651112223", "Vera", "vera@example.com").andExpect(status().isOk());
        reset(token).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_RESET_LINK"));
        reset(requestLink("vera@example.com")).andExpect(status().isOk());
    }

    @Test
    void linkFromAnUnfinishedRegistrationDoesNotOpenWhatTheClinicBooks() throws Exception {
        save("0669998887", "stranac@example.com", false);
        String token = requestLink("stranac@example.com");
        mvc.perform(as(doctor, json(post("/api/doctor/appointments/manual"), """
                        {"serviceId":%d,"startDateTime":"%s","patientPhone":"0669998887","patientFirstName":"Mira",
                         "patientLastName":"Prava"}""".formatted(checkup.getId(), MONDAY.atTime(11, 0)))))
                .andExpect(status().isCreated());
        reset(token).andExpect(status().isBadRequest());
    }

    @Test
    void ownerOfAnAccountKeepsPhoneAndEmail() throws Exception {
        fixtures.appointment(patient, doctor, checkup, MONDAY.atTime(10, 0), AppointmentStatus.CONFIRMED);
        change(doctor, patient, patient.getPhone(), "Ispravljeno", patient.getEmail()).andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ispravljeno"));
        change(doctor, patient, patient.getPhone(), "Ime", "drugi@example.com").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PATIENT_HAS_ACCOUNT"));
        change(doctor, patient, "0641234567", "Ime", patient.getEmail()).andExpect(status().isConflict());
    }

    @Test
    void phoneAndEmailBelongToOnePatient() throws Exception {
        change(doctor, walkIn, patient.getPhone(), "Vera", null).andExpect(jsonPath("$.code").value("PHONE_TAKEN"));
        change(doctor, walkIn, "0651112223", "Vera", patient.getEmail()).andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
        change(doctor, walkIn, "0651112224", "Vera", null).andExpect(jsonPath("$.phone").value("0651112224"));
        change(doctor, walkIn, "12", "", "x").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.phone").exists())
                .andExpect(jsonPath("$.errors.firstName").exists())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void doctorsSeeOnlyTheirOwnPatientsAndAdministratorsAll() throws Exception {
        save("0669998887", "stranac@example.com", false); // nobody's patient until the code is entered
        Doctor other = fixtures.workingDoctor();
        mvc.perform(as(doctor, get(PATIENTS))).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].phone").value("0651112223"));
        mvc.perform(as(other, get(PATIENTS))).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(asAdmin(other, get(PATIENTS))).andExpect(jsonPath("$.length()").value(2));

        mvc.perform(as(other, get(PATIENTS + "/" + walkIn.getId()))).andExpect(status().isNotFound());
        change(other, walkIn, "0651112223", "Vera", null).andExpect(status().isNotFound());
        mvc.perform(asAdmin(other, get(PATIENTS + "/" + walkIn.getId()))).andExpect(status().isOk());
        mvc.perform(as(patient, get(PATIENTS))).andExpect(status().isForbidden());
    }

    private Patient save(String phone, String email, boolean active) {
        return fixtures.save(Patient.builder().phone(phone).email(email).password("").firstName("Ime")
                .lastName("Pacijent").active(active).deleted(false).build());
    }

    private ResultActions change(Doctor by, Patient who, String phone, String firstName, String email) throws Exception {
        return mvc.perform(as(by, json(put(PATIENTS + "/" + who.getId()),
                "{\"phone\":\"%s\",\"firstName\":\"%s\",\"lastName\":\"Pacijent\",\"email\":%s}"
                        .formatted(phone, firstName, email == null ? null : '"' + email + '"'))));
    }

    private String requestLink(String email) throws Exception {
        mvc.perform(json(post("/api/auth/patient/forgot-password"), "{\"email\":\"%s\"}".formatted(email)))
                .andExpect(status().isOk());
        List<String> bodies = jdbc.queryForList("SELECT body FROM notifications WHERE recipient = ?", String.class, email);
        return bodies.getLast().replaceFirst("(?s).*token=(\\S+).*", "$1");
    }

    private ResultActions reset(String token) throws Exception {
        return mvc.perform(json(post("/api/auth/reset-password"),
                "{\"token\":\"%s\",\"newPassword\":\"nova-lozinka\"}".formatted(token)));
    }
}
