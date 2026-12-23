package com.dentalclinic.audit;

import com.dentalclinic.shared.audit.AuditEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
class AuditLogService {

    static final int PAGE_SIZE = 100;

    private final AuditLogRepository entries;
    private final Clock clock;

    @EventListener
    @Transactional
    public void record(AuditEvent event) {
        entries.save(AuditLogEntry.builder()
                .occurredAt(LocalDateTime.now(clock))
                .action(event.action().name())
                .actorRole(event.actor() == null ? null : event.actor().role().name())
                .actorId(event.actor() == null ? null : event.actor().id())
                .ipAddress(clientIp())
                .detail(event.detail())
                .build());
    }

    @Transactional(readOnly = true)
    List<AuditLogResponse> getBefore(Long id) {
        return entries.findByIdLessThanOrderByIdDesc(id, Limit.of(PAGE_SIZE)).stream().map(AuditLogResponse::from).toList();
    }

    private static String clientIp() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes request
                ? request.getRequest().getRemoteAddr() : null;
    }
}
