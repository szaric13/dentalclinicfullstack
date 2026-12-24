package com.dentalclinic.scheduling;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Finds the free start times of one doctor on one day. Plain Java: no database, no clock. */
final class SlotCalculator {

    static final int STEP_MINUTES = 30;

    /** Half-open: a period ending at 10:00 does not collide with one starting at 10:00. */
    record Period(LocalDateTime start, LocalDateTime end) {

        boolean overlaps(Period other) {
            return start.isBefore(other.end) && other.start.isBefore(end);
        }
    }

    private SlotCalculator() {
    }

    /**
     * @param busy      appointments and time off, in any order; may overlap or reach into other days
     * @param notBefore the current clinic time; slots must start after it
     */
    static List<LocalDateTime> freeSlots(LocalDate date, DoctorWorkingHours hours, int durationMinutes,
                                         List<Period> busy, LocalDateTime notBefore) {
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Duration must be positive: " + durationMinutes);
        }
        List<LocalDateTime> free = new ArrayList<>();
        for (Period shift : shifts(date, hours)) {
            for (LocalDateTime start = shift.start(); !start.plusMinutes(durationMinutes).isAfter(shift.end());
                 start = start.plusMinutes(STEP_MINUTES)) {
                Period slot = new Period(start, start.plusMinutes(durationMinutes));
                if (start.isAfter(notBefore) && busy.stream().noneMatch(slot::overlaps)) {
                    free.add(start);
                }
            }
        }
        return free;
    }

    /** The working day split by the break, so that a long treatment can never run into it. */
    private static List<Period> shifts(LocalDate date, DoctorWorkingHours hours) {
        LocalTime start = hours.getStartTime();
        LocalTime end = hours.getEndTime();
        LocalTime breakStart = hours.getBreakStart();
        LocalTime breakEnd = hours.getBreakEnd();
        if (breakStart == null || breakEnd == null || !breakStart.isBefore(breakEnd)) {
            return List.of(new Period(date.atTime(start), date.atTime(end)));
        }
        return List.of(new Period(date.atTime(start), date.atTime(breakStart)),
                new Period(date.atTime(breakEnd), date.atTime(end)));
    }
}
