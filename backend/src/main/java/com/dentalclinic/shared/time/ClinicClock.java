package com.dentalclinic.shared.time;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Appointment times are what the clock on the clinic's wall shows, whatever zone the server runs in.
 * Anything that compares them with "now" has to ask this class.
 */
@Component
public class ClinicClock {

    private final Clock clock;
    private final ZoneId zone;

    public ClinicClock(Clock clock, @Value("${clinic.time-zone}") ZoneId zone) {
        this.clock = clock;
        this.zone = zone;
    }

    public LocalDateTime now() {
        return LocalDateTime.now(clock.withZone(zone));
    }

    public LocalDate today() {
        return now().toLocalDate();
    }

    public Instant instant() {
        return clock.instant();
    }

    /** Deadlines in hours are measured on real instants: around a clock change a day has 23 or 25 hours. */
    public Instant toInstant(LocalDateTime clinicTime) {
        return clinicTime.atZone(zone).toInstant();
    }
}
