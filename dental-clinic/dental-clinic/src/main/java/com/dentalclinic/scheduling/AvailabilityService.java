package com.dentalclinic.scheduling;

import com.dentalclinic.catalog.DentalService;
import com.dentalclinic.catalog.ServiceCatalogService;
import com.dentalclinic.scheduling.SlotCalculator.Period;
import com.dentalclinic.shared.time.ClinicClock;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.staff.DoctorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
class AvailabilityService {

    private static final int SEARCH_DAYS = 14;
    private static final int MAX_ALTERNATIVES = 3;

    private final AppointmentRepository appointments;
    private final DoctorWorkingHoursRepository workingHours;
    private final TimeOffRepository timeOff;
    private final DoctorService doctorService;
    private final ServiceCatalogService catalog;
    private final ClinicClock clock;

    @Transactional(readOnly = true)
    List<LocalDateTime> getAvailableSlots(Long doctorId, Long serviceId, LocalDate date) {
        Doctor doctor = doctorService.getActive(doctorId);
        DentalService service = catalog.getBookable(serviceId);
        if (!doctor.covers(service.getSpecialization())) {
            return List.of();
        }
        return calendar(doctorId, date, date, null).freeSlots(date, service.getDurationMinutes());
    }

    /** The first few later days on which the doctor still has room. */
    @Transactional(readOnly = true)
    List<LocalDate> getAlternativeDates(Long doctorId, Long serviceId, LocalDate after) {
        Doctor doctor = doctorService.getActive(doctorId);
        DentalService service = catalog.getBookable(serviceId);
        if (!doctor.covers(service.getSpecialization())) {
            return List.of();
        }
        LocalDate first = after.plusDays(1);
        Calendar calendar = calendar(doctorId, first, first.plusDays(SEARCH_DAYS - 1), null);
        return first.datesUntil(first.plusDays(SEARCH_DAYS))
                .filter(day -> !calendar.freeSlots(day, service.getDurationMinutes()).isEmpty())
                .limit(MAX_ALTERNATIVES)
                .toList();
    }

    /**
     * Whether an appointment may start then. The answer is only reliable while the caller holds the doctor's lock.
     *
     * @param movedAppointmentId an appointment that is about to leave its current time, or null
     */
    boolean isFree(Long doctorId, int durationMinutes, LocalDateTime start, Long movedAppointmentId) {
        LocalDate day = start.toLocalDate();
        return calendar(doctorId, day, day, movedAppointmentId).freeSlots(day, durationMinutes).contains(start);
    }

    /** Loads the whole range at once, so searching two weeks costs the same three queries as one day. */
    private Calendar calendar(Long doctorId, LocalDate firstDay, LocalDate lastDay, Long ignoredAppointmentId) {
        LocalDateTime from = firstDay.atStartOfDay();
        LocalDateTime to = lastDay.plusDays(1).atStartOfDay();
        Map<Integer, DoctorWorkingHours> hoursByDay = workingHours.findByDoctorIdOrderByDayOfWeek(doctorId).stream()
                .collect(Collectors.toMap(DoctorWorkingHours::getDayOfWeek, Function.identity()));
        List<Period> busy = Stream.concat(
                appointments.findActiveOfDoctor(doctorId, from, to).stream()
                        .filter(a -> !a.getId().equals(ignoredAppointmentId))
                        .map(a -> new Period(a.getStartDateTime(), a.getEndDateTime())),
                timeOff.findAffectingDoctor(doctorId, from, to).stream()
                        .map(t -> new Period(t.getStart(), t.getEnd()))).toList();
        return new Calendar(hoursByDay, busy, clock.now());
    }

    private record Calendar(Map<Integer, DoctorWorkingHours> hoursByDay, List<Period> busy, LocalDateTime now) {

        List<LocalDateTime> freeSlots(LocalDate day, int durationMinutes) {
            DoctorWorkingHours hours = hoursByDay.get(day.getDayOfWeek().getValue());
            return hours == null ? List.of() : SlotCalculator.freeSlots(day, hours, durationMinutes, busy, now);
        }
    }
}
