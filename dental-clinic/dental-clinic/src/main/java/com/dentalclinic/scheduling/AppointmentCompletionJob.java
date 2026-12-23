package com.dentalclinic.scheduling;

import com.dentalclinic.shared.time.ClinicClock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Closes appointments whose time has passed, each in its own transaction. Safe to run on several instances. */
@Slf4j
@Component
@RequiredArgsConstructor
class AppointmentCompletionJob {

    private final AppointmentRepository appointments;
    private final AppointmentService appointmentService;
    private final ClinicClock clock;

    @Scheduled(fixedDelayString = "${clinic.scheduling.completion-interval:15m}",
            initialDelayString = "${clinic.scheduling.completion-initial-delay:1m}")
    void completeFinished() {
        for (Long id : appointments.findFinishedIds(clock.now())) {
            try {
                appointmentService.completeIfFinished(id);
            } catch (RuntimeException e) {
                log.warn("Appointment {} could not be completed; the next run will retry", id, e);
            }
        }
    }
}
