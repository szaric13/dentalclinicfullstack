package com.dentalclinic.scheduling;

import java.time.LocalDateTime;

record TimeOffResponse(Long id, LocalDateTime start, LocalDateTime end, String reason) {

    static TimeOffResponse from(TimeOff t) {
        return new TimeOffResponse(t.getId(), t.getStart(), t.getEnd(), t.getReason());
    }
}
