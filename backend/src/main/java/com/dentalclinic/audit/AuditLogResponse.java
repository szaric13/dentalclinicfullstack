package com.dentalclinic.audit;

import java.time.Instant;
import java.time.ZoneOffset;

record AuditLogResponse(Long id, Instant occurredAt, String action, String actorRole, Long actorId, String ipAddress,
                        String detail) {

    static AuditLogResponse from(AuditLogEntry e) {
        return new AuditLogResponse(e.getId(), e.getOccurredAt().toInstant(ZoneOffset.UTC), e.getAction(),
                e.getActorRole(), e.getActorId(), e.getIpAddress(), e.getDetail());
    }
}
