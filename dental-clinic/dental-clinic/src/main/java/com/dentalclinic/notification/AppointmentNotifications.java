package com.dentalclinic.notification;

import com.dentalclinic.scheduling.AppointmentEvent;
import com.dentalclinic.scheduling.AppointmentEvent.Party;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Queues messages in the transaction that changed the appointment: they exist exactly when the change does.
 * Whoever made the change already knows, so the other side is told; a patient's booking is acknowledged to both.
 */
@Component
@RequiredArgsConstructor
class AppointmentNotifications {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy. 'u' HH:mm");

    private final NotificationRepository notifications;
    private final Clock clock;

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(AppointmentEvent e) {
        String when = DATE_TIME.format(e.start());
        String doctor = "dr " + e.doctor().name();
        String patient = e.patient().name();
        switch (e.type()) {
            case BOOKED -> {
                if (e.byPatient()) {
                    toPatient(e, "Termin čeka potvrdu", "Primili smo zahtev za termin kod " + doctor + ", " + when
                            + " (" + e.serviceName() + "). Javićemo vam kada ga doktor potvrdi.");
                    toDoctor(e, "Novi zahtev za termin", patient + " želi termin " + when
                            + " (" + e.serviceName() + "). Potvrdite ga ili otkažite u doktorskom panelu.");
                } else {
                    toPatient(e, "Termin zakazan", "Zakazan vam je termin kod " + doctor + ", " + when
                            + " (" + e.serviceName() + ").");
                }
            }
            case CONFIRMED -> toPatient(e, "Termin potvrđen",
                    "Potvrđen je vaš termin kod " + doctor + ", " + when + " (" + e.serviceName() + ").");
            case RESCHEDULED -> {
                String change = " sa " + DATE_TIME.format(e.previousStart()) + " na " + when;
                if (e.byPatient()) {
                    toDoctor(e, "Termin pomeren", patient + " je pomerio/la termin" + change
                            + ". Novo vreme čeka vašu potvrdu.");
                } else {
                    toPatient(e, "Termin pomeren", "Vaš termin kod " + doctor + " je pomeren" + change + ".");
                }
            }
            case CANCELLED -> {
                if (e.byPatient()) {
                    toDoctor(e, "Termin otkazan", patient + " je otkazao/la termin " + when + ".");
                } else {
                    toPatient(e, "Termin otkazan", "Otkazan je vaš termin kod " + doctor + ", " + when + "."
                            + (e.reason() == null ? "" : " Razlog: " + e.reason() + ".")
                            + " Možete zakazati novi na sajtu ili telefonom.");
                }
            }
        }
    }

    private void toPatient(AppointmentEvent e, String subject, String text) {
        enqueue(e.patient(), subject, text);
    }

    private void toDoctor(AppointmentEvent e, String subject, String text) {
        enqueue(e.doctor(), subject, text);
    }

    /** Email is free, so SMS is used only for those who have no address. */
    private void enqueue(Party to, String subject, String text) {
        LocalDateTime now = LocalDateTime.now(clock);
        if (to.email() != null && !to.email().isBlank()) {
            notifications.save(Notification.email(to.email(), subject + " – Ordinacija dr Zarić",
                    "Poštovani " + to.name() + ",\n\n" + text + "\n\nOrdinacija dr Zarić", now));
        } else if (to.phone() != null && !to.phone().isBlank()) {
            notifications.save(Notification.sms(to.phone(), "Ordinacija dr Zarić: " + text, now));
        }
    }
}
