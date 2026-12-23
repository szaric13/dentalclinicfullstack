package com.dentalclinic.scheduling;

import com.dentalclinic.shared.email.EmailDelivery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Reminds patients of tomorrow's appointments, each in its own transaction. Safe to run on several instances. */
@Slf4j
@Component
@RequiredArgsConstructor
class AppointmentReminderJob {

    private final AppointmentService appointmentService;
    private final EmailDelivery email;

    @Scheduled(fixedDelayString = "${clinic.scheduling.reminder-interval:10m}",
            initialDelayString = "${clinic.scheduling.reminder-initial-delay:1m}")
    void remind() {
        if (!email.isAvailable()) {
            return; // the history must not claim that a patient was reminded
        }
        for (Long id : appointmentService.findIdsToRemind()) {
            try {
                appointmentService.remindIfDue(id);
            } catch (RuntimeException e) {
                log.warn("The patient of appointment {} could not be reminded; the next run will retry", id, e);
            }
        }
    }
}
