package com.dentalclinic.notification;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/** The database side of delivery. Transactions are short: none is open while a provider is being called. */
@Slf4j
@Component
@RequiredArgsConstructor
class NotificationQueue {

    private static final Duration LEASE = Duration.ofMinutes(5);

    private final NotificationRepository notifications;
    private final NotificationProperties properties;
    private final Clock clock;

    @Transactional
    List<Notification> claimDue(int limit) {
        LocalDateTime now = now();
        List<Notification> due = notifications.lockDue(now, limit);
        due.forEach(n -> n.claim(now, LEASE));
        return due;
    }

    @Transactional
    void markSent(Long id) {
        notifications.findById(id).orElseThrow().markSent(now());
    }

    @Transactional
    void markExpired(Long id) {
        notifications.findById(id).orElseThrow().markFailed("Expired before it could be delivered");
        log.warn("Notification {} expired before it could be delivered", id);
    }

    @Transactional
    void markAttemptFailed(Long id, String error) {
        Notification n = notifications.findById(id).orElseThrow();
        List<Duration> delays = properties.retryDelays();
        if (n.getAttempts() > delays.size()) {
            n.markFailed(error);
            log.error("Notification {} failed permanently after {} attempts: {}", id, n.getAttempts(), error);
        } else {
            Duration delay = delays.get(n.getAttempts() - 1);
            n.retryAt(now().plus(delay), error);
            log.warn("Notification {} failed (attempt {}), next attempt in {}: {}", id, n.getAttempts(), delay, error);
        }
    }

    @Transactional
    int deleteOld() {
        return notifications.deleteFinishedBefore(now().minus(properties.retention()));
    }

    boolean isExpired(Notification n) {
        return n.isExpired(now());
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
