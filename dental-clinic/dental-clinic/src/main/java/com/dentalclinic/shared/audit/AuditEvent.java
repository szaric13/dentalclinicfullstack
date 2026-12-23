package com.dentalclinic.shared.audit;

import com.dentalclinic.shared.security.AuthenticatedUser;

/**
 * Something that has to be traceable later. Published inside the transaction it belongs to.
 *
 * @param actor  null if nobody was signed in
 * @param detail never a password, code, token or full phone number
 */
public record AuditEvent(Action action, AuthenticatedUser actor, String detail) {

    public enum Action {
        LOGIN_SUCCEEDED, LOGIN_FAILED, LOGIN_BLOCKED, LOGOUT, SESSION_TOKEN_REUSED,
        PATIENT_REGISTERED, PATIENT_CHANGED, EMAIL_VERIFIED, PASSWORD_RESET, PASSWORD_CHANGED,
        DOCTOR_CREATED, DOCTOR_CHANGED, DOCTOR_ACTIVATED, DOCTOR_DEACTIVATED,
        SERVICE_CREATED, SERVICE_CHANGED
    }

    /** Enough to recognise an identifier in an investigation, not enough to learn it from the log. */
    public static String mask(String identifier) {
        int visible = Math.min(3, identifier.length() / 3);
        return "***" + identifier.substring(identifier.length() - visible);
    }
}
