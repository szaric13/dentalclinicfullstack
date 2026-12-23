package com.dentalclinic.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/audit-log")
@RequiredArgsConstructor
class AuditLogController {

    private final AuditLogService auditLog;

    /** Newest first, 100 at a time; pass the last id received to continue. */
    @GetMapping
    List<AuditLogResponse> entries(@RequestParam(defaultValue = "" + Long.MAX_VALUE) Long before) {
        return auditLog.getBefore(before);
    }
}
