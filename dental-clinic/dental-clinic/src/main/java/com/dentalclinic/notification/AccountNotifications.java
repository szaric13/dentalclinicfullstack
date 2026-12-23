package com.dentalclinic.notification;

import com.dentalclinic.identity.PasswordResetRequested;
import com.dentalclinic.identity.PhoneCodeIssued;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Codes and links are not sent once they have expired, and are erased from the queue after delivery. */
@Component
@RequiredArgsConstructor
class AccountNotifications {

    private final NotificationRepository notifications;
    private final NotificationProperties properties;
    private final Clock clock;

    @EventListener
    @Transactional
    public void on(PhoneCodeIssued e) {
        notifications.save(Notification.sms(e.phone(),
                        "Ordinacija dr Zarić: vaš kod je " + e.code() + ". Ne delite ga ni sa kim.", now())
                .sensitiveUntil(LocalDateTime.ofInstant(e.expiresAt(), ZoneOffset.UTC)));
    }

    @EventListener
    @Transactional
    public void on(PasswordResetRequested e) {
        String link = properties.publicUrl() + "/reset-password?token=" + e.token();
        notifications.save(Notification.email(e.email(), "Postavljanje lozinke – Ordinacija dr Zarić",
                        "Otvorite ovaj link da postavite novu lozinku:\n" + link
                                + "\n\nAko niste vi tražili promenu, zanemarite ovu poruku.\n\nOrdinacija dr Zarić", now())
                .sensitiveUntil(LocalDateTime.ofInstant(e.expiresAt(), ZoneOffset.UTC)));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
