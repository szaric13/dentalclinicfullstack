package com.dentalclinic.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** A clock that stands still until a test moves it. */
public class TestClock extends Clock {

    public static final ZoneId CLINIC_ZONE = ZoneId.of("Europe/Belgrade");
    /** A Friday. */
    public static final LocalDateTime START = LocalDateTime.of(2030, 1, 4, 10, 0);

    private volatile Instant now;

    TestClock() {
        reset();
    }

    public final void reset() {
        setClinicTime(START);
    }

    public final void setClinicTime(LocalDateTime clinicTime) {
        now = clinicTime.atZone(CLINIC_ZONE).toInstant();
    }

    public void advance(Duration duration) {
        now = now.plus(duration);
    }

    @Override
    public Instant instant() {
        return now;
    }

    @Override
    public ZoneId getZone() {
        return ZoneId.of("UTC");
    }

    /** Must follow later changes of this clock, so it cannot be a fixed copy. */
    @Override
    public Clock withZone(ZoneId zone) {
        TestClock original = this;
        return new Clock() {
            @Override
            public ZoneId getZone() {
                return zone;
            }

            @Override
            public Clock withZone(ZoneId other) {
                return original.withZone(other);
            }

            @Override
            public Instant instant() {
                return original.instant();
            }
        };
    }
}
