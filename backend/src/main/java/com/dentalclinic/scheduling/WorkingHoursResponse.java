package com.dentalclinic.scheduling;

import java.time.LocalTime;

record WorkingHoursResponse(int dayOfWeek, LocalTime startTime, LocalTime endTime, LocalTime breakStart,
                            LocalTime breakEnd) {

    static WorkingHoursResponse from(DoctorWorkingHours h) {
        return new WorkingHoursResponse(h.getDayOfWeek(), h.getStartTime(), h.getEndTime(), h.getBreakStart(),
                h.getBreakEnd());
    }
}
