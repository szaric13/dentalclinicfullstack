package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Walk-in patients used to get the password "temp123" and a phone marked as verified, so anyone who knew the
 * number could sign in. Those who still have that password must now set one through a code sent to their phone.
 * Walk-ins are recognised by the missing email (see V2). Needs Java because SQL cannot check a bcrypt hash.
 */
public class V5__Lock_walk_in_default_passwords extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws SQLException {
        Connection connection = context.getConnection();
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        List<Long> affected = new ArrayList<>();
        try (Statement select = connection.createStatement();
             ResultSet rows = select.executeQuery("SELECT id, password FROM patients WHERE email IS NULL")) {
            while (rows.next()) {
                if (encoder.matches("temp123", rows.getString("password"))) {
                    affected.add(rows.getLong("id"));
                }
            }
        }
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE patients SET password = '', phone_verified = 0 WHERE id = ?")) {
            for (Long id : affected) {
                update.setLong(1, id);
                update.executeUpdate();
            }
        }
    }
}
