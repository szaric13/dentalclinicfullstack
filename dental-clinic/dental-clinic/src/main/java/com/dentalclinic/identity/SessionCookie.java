package com.dentalclinic.identity;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Keeps the refresh token where scripts of the page cannot read it. The browser returns the cookie to the
 * authentication endpoints only, and never with a request that another site has caused.
 */
@Component
@RequiredArgsConstructor
class SessionCookie {

    static final String NAME = "refresh_token";

    private final IdentityProperties properties;

    ResponseEntity<AccessToken> signIn(TokenPair tokens, HttpServletRequest request) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(tokens.refreshToken(), properties.refreshTokenLifetime(), request))
                .body(new AccessToken(tokens.accessToken()));
    }

    ResponseEntity<Void> signOut(HttpServletRequest request) {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO, request)).build();
    }

    /** Local development has no HTTPS; behind a proxy the request counts as secure if the browser used HTTPS. */
    private static String cookie(String value, Duration lifetime, HttpServletRequest request) {
        return ResponseCookie.from(NAME, value).httpOnly(true).secure(request.isSecure()).sameSite("Strict")
                .path("/api/auth").maxAge(lifetime).build().toString();
    }

    record AccessToken(String accessToken) {
    }
}
