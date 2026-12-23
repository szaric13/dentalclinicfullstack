package com.dentalclinic.identity;

import java.time.Instant;

/** A one-time code has to reach the owner of the email address. */
public record EmailCodeIssued(String email, String code, Instant expiresAt) {

    /** Events may be logged by the framework; the code must not be. */
    @Override
    public String toString() {
        return "EmailCodeIssued[expiresAt=" + expiresAt + "]";
    }
}
