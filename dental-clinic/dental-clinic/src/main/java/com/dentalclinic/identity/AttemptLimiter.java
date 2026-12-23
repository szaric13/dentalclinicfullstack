package com.dentalclinic.identity;

import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts attempts per key in fixed time windows. Kept in memory: with several instances each allows its own share,
 * and a restart forgets the counts. Both only soften the limit, and avoid a database write per failed login.
 */
@Component
@RequiredArgsConstructor
public class AttemptLimiter {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final Clock clock;

    public enum Limit {
        /** Stops guessing from one place... */
        LOGIN_FROM_ADDRESS(5, Duration.ofMinutes(15)),
        /** ...and from many places, high enough that a stranger cannot easily lock somebody out. */
        LOGIN(50, Duration.ofMinutes(15)),
        /** Nobody should be flooded with codes and links they did not ask for. */
        CODE_TO_RECIPIENT(5, Duration.ofHours(1)),
        CODE_FROM_ADDRESS(20, Duration.ofHours(1)),
        /** Guesses of codes and reset tokens across accounts. */
        GUESS_FROM_ADDRESS(30, Duration.ofMinutes(15)),
        /** Messages from the contact form. */
        MESSAGE_FROM_ADDRESS(5, Duration.ofHours(1));

        private final int max;
        private final Duration period;

        Limit(int max, Duration period) {
            this.max = max;
            this.period = period;
        }
    }

    private record Window(Instant end, int count) {
    }

    boolean isExhausted(Limit limit, String key) {
        Window window = windows.get(id(limit, key));
        return window != null && window.end().isAfter(clock.instant()) && window.count() >= limit.max;
    }

    void record(Limit limit, String key) {
        Instant now = clock.instant();
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.values().removeIf(w -> !w.end().isAfter(now));
        }
        windows.compute(id(limit, key), (k, w) -> w == null || !w.end().isAfter(now)
                ? new Window(now.plus(limit.period), 1) : new Window(w.end(), w.count() + 1));
    }

    /** Counts this attempt and refuses it if there were too many before it. */
    public void require(Limit limit, String key) {
        if (isExhausted(limit, key)) {
            throw tooMany();
        }
        record(limit, key);
    }

    void clear(Limit limit, String key) {
        windows.remove(id(limit, key));
    }

    public void reset() {
        windows.clear();
    }

    static BusinessException tooMany() {
        return BusinessException.rateLimited("TOO_MANY_ATTEMPTS", "Previše pokušaja. Pokušajte ponovo kasnije.");
    }

    private static String id(Limit limit, String key) {
        return limit + ":" + key.toLowerCase(java.util.Locale.ROOT);
    }
}
