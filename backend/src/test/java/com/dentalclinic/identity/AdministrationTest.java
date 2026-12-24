package com.dentalclinic.identity;

import com.dentalclinic.staff.Doctor;
import com.dentalclinic.support.Fixtures;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestPropertySource(properties = "identity.admin-email=sef@example.com")
class AdministrationTest extends IdentityTest {

    private static final String NEW_DOCTOR = """
            {"firstName":"Mila","lastName":"Milić","email":"mila@example.com","specialization":"Protetika"}""";

    @Autowired private IdentityMaintenance maintenance;

    @Test
    void configuredDoctorBecomesAdministrator() throws Exception {
        Doctor chief = fixtures.save(Doctor.builder().firstName("Š").lastName("Ef").email("sef@example.com")
                .password(fixtures.doctor().getPassword()).active(true).deleted(false).build());
        maintenance.checkDoctorAccounts();
        String token = accessToken(loginDoctor(chief.getEmail(), Fixtures.PASSWORD));
        mvc.perform(bearer(get("/api/admin/doctors"), token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(bearer(get("/api/doctor/profile"), token)).andExpect(status().isOk());
    }

    @Test
    void newDoctorChoosesTheFirstPassword() throws Exception {
        Doctor admin = fixtures.doctor();
        mvc.perform(asAdmin(admin, json(post("/api/admin/doctors"), NEW_DOCTOR))).andExpect(status().isCreated());
        mvc.perform(asAdmin(admin, json(post("/api/admin/doctors"), NEW_DOCTOR))).andExpect(status().isConflict());
        auth("/reset-password", "{'token':'%s','newPassword':'prva-lozinka'}".formatted(lastResetToken()))
                .andExpect(status().isOk());
        loginDoctor("mila@example.com", "prva-lozinka").andExpect(status().isOk());
    }

    @Test
    void administrationIsClosedToEveryoneElse() throws Exception {
        for (String path : new String[]{"/api/admin/doctors", "/api/admin/audit-log", "/api/admin/closures"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(as(fixtures.patient(), get(path))).andExpect(status().isForbidden());
            mvc.perform(as(fixtures.doctor(), get(path))).andExpect(status().isForbidden());
            mvc.perform(asAdmin(fixtures.doctor(), get(path))).andExpect(status().isOk());
        }
    }

    @Test
    void administratorCannotLockThemselfOut() throws Exception {
        Doctor admin = fixtures.doctor();
        mvc.perform(asAdmin(admin, put("/api/admin/doctors/" + admin.getId() + "/deactivate")))
                .andExpect(status().isConflict());
    }

    @Test
    void auditLogShowsTheEventButNotTheIdentifier() throws Exception {
        String phone = fixtures.patient().getPhone();
        loginPatient(phone, "pogrešna");
        String log = mvc.perform(asAdmin(fixtures.doctor(), get("/api/admin/audit-log")))
                .andExpect(jsonPath("$[0].action").value("LOGIN_FAILED"))
                .andExpect(jsonPath("$[0].ipAddress").value("127.0.0.1"))
                .andReturn().getResponse().getContentAsString();
        assertThat(log).doesNotContain(phone);
    }
}
