package com.dentalclinic.shared.security;

public enum Role {
    PATIENT, DOCTOR, ADMIN;

    public String authority() {
        return "ROLE_" + name();
    }
}
