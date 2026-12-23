package com.dentalclinic.notification;

import com.dentalclinic.identity.PasswordResetRequested;
import com.dentalclinic.identity.EmailCodeIssued;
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
    public void on(EmailCodeIssued e) {
        notifications.save(Notification.email(e.email(), "Kod za Vaš nalog – Ordinacija dr Zarić",
                        "Vaš kod je " + e.code() + ". Važi 10 minuta.\n\nUpišite ga na sajtu da završite otvaranje "
                                + "naloga.\n\nAko niste Vi otvarali nalog, zanemarite ovu poruku.\n\nOrdinacija dr Zarić",
                        now())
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
