package com.dentalclinic.identity;

import java.time.Instant;

/** A link with this token has to reach the owner of the email address. */
public record PasswordResetRequested(String email, String token, Instant expiresAt) {

    @Override
    public String toString() {
        return "PasswordResetRequested[expiresAt=" + expiresAt + "]";
    }
}
