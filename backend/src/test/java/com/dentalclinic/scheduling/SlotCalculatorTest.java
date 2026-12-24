package com.dentalclinic.scheduling;

import com.dentalclinic.scheduling.SlotCalculator.Period;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SlotCalculatorTest {

    private static final LocalDate DAY = LocalDate.of(2030, 1, 7);
    private static final LocalDateTime LONG_AGO = DAY.minusYears(1).atStartOfDay();

    @Test
    void lastSlotEndsExactlyAtClosingTime() {
        assertThat(slots(hours("08:00", "10:00", null, null), 60, LONG_AGO)).containsExactly("08:00", "08:30", "09:00");
    }

    @Test
    void longTreatmentNeverRunsIntoTheBreak() {
        assertThat(slots(hours("08:00", "14:00", "12:00", "12:30"), 60, LONG_AGO))
                .containsExactly("08:00", "08:30", "09:00", "09:30", "10:00", "10:30", "11:00", "12:30", "13:00");
    }

    @Test
    void adjacentAppointmentsDoNotCollideButOverlappingOnesDo() {
        assertThat(slots(hours("08:00", "11:00", null, null), 30, LONG_AGO, period("09:00", "09:45")))
                .containsExactly("08:00", "08:30", "10:00", "10:30");
    }

    @Test
    void longTreatmentDoesNotFitInAShortGap() {
        assertThat(slots(hours("08:00", "10:00", null, null), 60, LONG_AGO, period("08:30", "09:00")))
                .containsExactly("09:00");
    }

    @Test
    void onlyFutureSlotsAreOffered() {
        assertThat(slots(hours("08:00", "10:00", null, null), 30, DAY.atTime(8, 30))).containsExactly("09:00", "09:30");
    }

    @Test
    void absenceSpanningSeveralDaysBlocksTheWholeDay() {
        Period vacation = new Period(DAY.minusDays(3).atStartOfDay(), DAY.plusDays(3).atStartOfDay());
        assertThat(slots(hours("08:00", "16:00", null, null), 30, LONG_AGO, vacation)).isEmpty();
    }

    @Test
    void treatmentLongerThanTheShiftHasNoSlots() {
        assertThat(slots(hours("08:00", "10:00", null, null), 180, LONG_AGO)).isEmpty();
    }

    private static List<String> slots(DoctorWorkingHours hours, int minutes, LocalDateTime notBefore, Period... busy) {
        return SlotCalculator.freeSlots(DAY, hours, minutes, List.of(busy), notBefore).stream()
                .map(slot -> slot.toLocalTime().toString()).toList();
    }

    private static Period period(String from, String to) {
        return new Period(DAY.atTime(LocalTime.parse(from)), DAY.atTime(LocalTime.parse(to)));
    }

    private static DoctorWorkingHours hours(String start, String end, String breakStart, String breakEnd) {
        return DoctorWorkingHours.builder().dayOfWeek(1)
                .startTime(LocalTime.parse(start)).endTime(LocalTime.parse(end))
                .breakStart(breakStart == null ? null : LocalTime.parse(breakStart))
                .breakEnd(breakEnd == null ? null : LocalTime.parse(breakEnd)).build();
    }
}
