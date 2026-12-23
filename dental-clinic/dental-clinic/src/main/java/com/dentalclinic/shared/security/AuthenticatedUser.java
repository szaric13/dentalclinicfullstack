package com.dentalclinic.shared.security;

/** The caller, as established by the access token. Patient and doctor ids are separate sequences. */
public record AuthenticatedUser(Long id, Role role) {
}
