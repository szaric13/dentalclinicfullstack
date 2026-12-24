package com.dentalclinic.notification;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.LocalDateTime;

/** An outgoing message and its delivery state. All times are UTC. */
@Entity
@Table(name = "notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class Notification {

    enum Channel { EMAIL, SMS }

    enum Status { PENDING, SENT, FAILED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(10)")
    private Channel channel;

    @Column(nullable = false)
    private String recipient;

    /** Where an answer to an email should go, if not to its sender. */
    @Column(name = "reply_to")
    private String replyTo;

    private String subject;

    @Column(columnDefinition = "TEXT")
    private String body;

    @Column(name = "is_sensitive", nullable = false)
    private boolean sensitive;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(10)")
    private Status status = Status.PENDING;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "next_attempt_at", nullable = false)
    private LocalDateTime nextAttemptAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "last_error", length = 500)
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    static Notification email(String to, String subject, String body, LocalDateTime now) {
        Notification n = new Notification();
        n.channel = Channel.EMAIL;
        n.recipient = to;
        n.subject = subject;
        n.body = body;
        n.createdAt = now;
        n.nextAttemptAt = now;
        return n;
    }

    static Notification sms(String to, String body, LocalDateTime now) {
        Notification n = email(to, null, body, now);
        n.channel = Channel.SMS;
        return n;
    }

    Notification uselessAfter(LocalDateTime expiry) {
        expiresAt = expiry;
        return this;
    }

    /** Contains a code or a link that gives access to an account. */
    Notification sensitiveUntil(LocalDateTime expiry) {
        sensitive = true;
        return uselessAfter(expiry);
    }

    /** Written by a visitor of the site: the clinic answers them directly and nothing is kept once it is delivered. */
    Notification onBehalfOf(String visitorEmail) {
        replyTo = visitorEmail;
        sensitive = true;
        return this;
    }

    /** If the process dies while sending, the message becomes due again after the lease. */
    void claim(LocalDateTime now, Duration lease) {
        attempts++;
        nextAttemptAt = now.plus(lease);
    }

    boolean isExpired(LocalDateTime now) {
        return expiresAt != null && !expiresAt.isAfter(now);
    }

    void markSent(LocalDateTime now) {
        status = Status.SENT;
        sentAt = now;
        lastError = null;
        eraseSecrets();
    }

    void retryAt(LocalDateTime next, String error) {
        nextAttemptAt = next;
        lastError = shorten(error);
    }

    void markFailed(String error) {
        status = Status.FAILED;
        lastError = shorten(error);
        // A code is worthless by now; a visitor's message is not, and can still be delivered by hand.
        if (expiresAt != null) {
            eraseSecrets();
        }
    }

    private void eraseSecrets() {
        if (sensitive) {
            body = null;
        }
    }

    private static String shorten(String error) {
        return error.length() <= 500 ? error : error.substring(0, 500);
    }
}
