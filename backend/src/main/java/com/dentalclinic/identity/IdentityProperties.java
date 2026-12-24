package com.dentalclinic.identity;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * @param jwtSecret  at least 32 bytes; if empty, a random key is used and every restart ends all access tokens
 * @param adminEmail the doctor with this address becomes an administrator at startup
 */
@ConfigurationProperties("identity")
record IdentityProperties(@DefaultValue("") String jwtSecret,
                          @DefaultValue("15m") Duration accessTokenLifetime,
                          @DefaultValue("7d") Duration refreshTokenLifetime,
                          @DefaultValue("") String adminEmail) {
}
