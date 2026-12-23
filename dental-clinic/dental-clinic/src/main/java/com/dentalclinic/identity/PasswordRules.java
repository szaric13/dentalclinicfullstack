package com.dentalclinic.identity;

import com.dentalclinic.shared.error.BusinessException;

import java.nio.charset.StandardCharsets;

final class PasswordRules {

    private static final int MIN_LENGTH = 8;
    /** bcrypt ignores or rejects anything longer, depending on the version. */
    private static final int MAX_BYTES = 72;

    private PasswordRules() {
    }

    static void check(String password) {
        if (password.length() < MIN_LENGTH) {
            throw BusinessException.invalid("WEAK_PASSWORD", "Lozinka mora imati bar " + MIN_LENGTH + " karaktera.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw BusinessException.invalid("PASSWORD_TOO_LONG", "Lozinka je predugačka.");
        }
    }
}
