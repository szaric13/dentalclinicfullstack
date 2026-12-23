package com.dentalclinic.scheduling;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

record AppointmentHistoryResponse(String action, String fromStatus, String toStatus, LocalDateTime previousStart,
                                  LocalDateTime start, String actor, String reason, Instant occurredAt) {

    static AppointmentHistoryResponse from(AppointmentHistoryEntry e) {
        return new AppointmentHistoryResponse(e.getAction().name(),
                e.getFromStatus() == null ? null : e.getFromStatus().name(), e.getToStatus().name(),
                e.getPreviousStart(), e.getStart(), e.getActorRole(), e.getReason(),
                e.getOccurredAt().toInstant(ZoneOffset.UTC));
    }
}
