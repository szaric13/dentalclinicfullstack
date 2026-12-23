package com.dentalclinic.database;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Upgrades a database as the old application left it, including the damage its bugs could cause. */
@Testcontainers
class MigrationTest {

    @Container
    private static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.0");

    private JdbcTemplate jdbc;

    @BeforeEach
    void createOldDatabase() {
        jdbc = new JdbcTemplate(new DriverManagerDataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword()));
        flyway("1").clean();
        flyway("1").migrate();
        jdbc.execute("DROP TABLE flyway_schema_history"); // the old application did not use Flyway
        jdbc.update("INSERT INTO patients (id, active, deleted, email, password, phone, phone_verified) VALUES "
                + "(1, 1, 0, 'ana@example.com', 'hash', '0601', 1), (2, 1, 0, '0602@temp.com', 'hash', '0602', 1)");
        jdbc.update("INSERT INTO doctors (id, active, deleted, email, first_name, last_name, password) "
                + "VALUES (1, 1, 0, 'd@example.com', 'D', 'D', 'hash')");
        jdbc.update("INSERT INTO services (id, active, deleted, duration_minutes, name) VALUES (1, 1, 0, 30, 'Pregled')");
    }

    @Test
    void existingDoubleBookingsSurviveButNoNewOnesArePossible() {
        appointment(1, "09:00", "SCHEDULED");
        appointment(2, "09:00", "CONFIRMED");
        appointment(3, "09:00", "CANCELLED");
        upgrade();

        assertThat(count("appointments")).isEqualTo(3);
        assertThatThrownBy(() -> appointment(4, "09:00", "SCHEDULED")).isInstanceOf(DuplicateKeyException.class);
        appointment(5, "10:00", "SCHEDULED");
        assertThatThrownBy(() -> jdbc.update("UPDATE appointments SET start_date_time = '2030-01-07 10:00' WHERE id = 2"))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void duplicateWorkingHoursAreArchived() {
        for (int id = 1; id <= 2; id++) {
            jdbc.update("INSERT INTO doctor_working_hours (id, day_of_week, start_time, end_time, doctor_id) "
                    + "VALUES (?, 1, '08:00', ?, 1)", id, "1" + id + ":00");
        }
        upgrade();
        assertThat(jdbc.queryForList("SELECT id FROM doctor_working_hours", Long.class)).containsExactly(2L);
        assertThat(jdbc.queryForList("SELECT id FROM doctor_working_hours_archive", Long.class)).containsExactly(1L);
    }

    @Test
    void inventedEmailsAreRemovedAndRealOnesKept() {
        upgrade();
        assertThat(jdbc.queryForList("SELECT email FROM patients ORDER BY id", String.class))
                .containsExactly("ana@example.com", null);
    }

    @Test
    void sessionsSurviveTheMoveToHashedTokens() {
        jdbc.update("INSERT INTO refresh_tokens (expiry_date, revoked, token, patient_id) VALUES (NOW(), 0, 'abc', 1)");
        upgrade();
        assertThat(jdbc.queryForObject("SELECT token FROM refresh_tokens", String.class))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void onlyWalkInsWithTheKnownDefaultPasswordAreLocked() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
        jdbc.update("UPDATE patients SET password = ?", encoder.encode("temp123"));
        jdbc.update("INSERT INTO patients (id, active, deleted, email, password, phone, phone_verified) "
                + "VALUES (3, 1, 0, '0603@temp.com', ?, '0603', 1)", encoder.encode("sopstvena"));
        upgrade();
        assertThat(jdbc.queryForList("SELECT id FROM patients WHERE phone_verified = 1 AND password <> '' ORDER BY id",
                Long.class)).containsExactly(1L, 3L);
    }

    private void appointment(long id, String time, String status) {
        jdbc.update("INSERT INTO appointments (id, start_date_time, end_date_time, status, doctor_id, patient_id, service_id) "
                        + "VALUES (?, ?, ?, ?, 1, 1, 1)", id, "2030-01-07 " + time, "2030-01-07 23:00", status);
    }

    private Integer count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    private void upgrade() {
        flyway("latest").migrate();
    }

    private static Flyway flyway(String target) {
        return Flyway.configure().dataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword())
                .baselineOnMigrate(true).baselineVersion("1").target(target).cleanDisabled(false).load();
    }
}
