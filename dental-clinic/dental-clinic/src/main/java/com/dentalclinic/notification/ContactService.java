package com.dentalclinic.notification;

import com.dentalclinic.identity.AttemptLimiter;
import com.dentalclinic.identity.AttemptLimiter.Limit;
import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/** Forwards messages of visitors to the mailbox of the clinic. */
@Service
@RequiredArgsConstructor
class ContactService {

    private final NotificationRepository notifications;
    private final NotificationProperties properties;
    private final AttemptLimiter limiter;
    private final Clock clock;

    boolean isAvailable() {
        return "smtp".equals(properties.email().provider()) && !properties.email().clinicInbox().isBlank();
    }

    @Transactional
    void send(ContactRequest request, String address) {
        if (!isAvailable()) {
            throw BusinessException.unavailable("CONTACT_UNAVAILABLE",
                    "Poruke preko sajta trenutno ne rade. Pozovite ordinaciju.");
        }
        limiter.require(Limit.MESSAGE_FROM_ADDRESS, address);
        if (request.website() != null && !request.website().isBlank()) {
            return; // A program is not told that it was recognised.
        }
        String phone = request.phone() == null || request.phone().isBlank() ? "nije naveden" : request.phone().strip();
        String body = request.message().strip() + "\n\n--\n" + request.name().strip() + "\nEmail: " + request.email()
                + "\nTelefon: " + phone + "\n\nPoslato preko kontakt forme na sajtu. Odgovor na ovaj email stiže pošiljaocu.";
        notifications.save(Notification.email(properties.email().clinicInbox(),
                "Poruka sa sajta: " + request.name().strip(), body, LocalDateTime.now(clock))
                .onBehalfOf(request.email()));
    }
}
