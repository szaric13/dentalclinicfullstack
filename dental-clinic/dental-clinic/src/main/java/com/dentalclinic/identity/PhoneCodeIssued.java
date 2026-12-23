package com.dentalclinic.identity;

import java.time.Instant;

/** A one-time code has to reach the owner of the phone. */
public record PhoneCodeIssued(String phone, String code, Instant expiresAt) {

    /** Events may be logged by the framework; the code must not be. */
    @Override
    public String toString() {
        return "PhoneCodeIssued[expiresAt=" + expiresAt + "]";
    }
}
