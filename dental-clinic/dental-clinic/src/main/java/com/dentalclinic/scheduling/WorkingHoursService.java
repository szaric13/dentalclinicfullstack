package com.dentalclinic.scheduling;

import com.dentalclinic.shared.error.BusinessException;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.staff.DoctorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

/** Changing the hours affects new bookings only; existing appointments stay as agreed with the patient. */
@Service
@RequiredArgsConstructor
class WorkingHoursService {

    private static final LocalTime CLINIC_OPENS = LocalTime.of(8, 0);
    private static final LocalTime CLINIC_CLOSES = LocalTime.of(19, 0);
    private static final LocalTime CLINIC_CLOSES_SATURDAY = LocalTime.of(12, 0);

    private final DoctorWorkingHoursRepository workingHours;
    private final DoctorService doctorService;

    @Transactional(readOnly = true)
    List<WorkingHoursResponse> get(Long doctorId) {
        return workingHours.findByDoctorIdOrderByDayOfWeek(doctorId).stream().map(WorkingHoursResponse::from).toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    WorkingHoursResponse set(Long doctorId, WorkingHoursRequest request) {
        validate(request);
        Doctor doctor = doctorService.lockActive(doctorId);
        DoctorWorkingHours hours = workingHours.findByDoctorIdAndDayOfWeek(doctorId, request.dayOfWeek())
                .orElseGet(() -> DoctorWorkingHours.builder().doctor(doctor).dayOfWeek(request.dayOfWeek()).build());
        hours.setStartTime(request.startTime());
        hours.setEndTime(request.endTime());
        hours.setBreakStart(request.breakStart());
        hours.setBreakEnd(request.breakEnd());
        return WorkingHoursResponse.from(workingHours.save(hours));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    void remove(Long doctorId, int dayOfWeek) {
        doctorService.lockActive(doctorId);
        workingHours.findByDoctorIdAndDayOfWeek(doctorId, dayOfWeek).ifPresent(workingHours::delete);
    }

    private static void validate(WorkingHoursRequest r) {
        LocalTime closes = r.dayOfWeek() == DayOfWeek.SATURDAY.getValue() ? CLINIC_CLOSES_SATURDAY : CLINIC_CLOSES;
        if (r.startTime().isBefore(CLINIC_OPENS) || r.endTime().isAfter(closes)) {
            throw invalid("Radno vreme mora biti između " + CLINIC_OPENS + " i " + closes + ".");
        }
        if (!r.startTime().isBefore(r.endTime())) {
            throw invalid("Vreme početka mora biti pre vremena kraja.");
        }
        if (r.breakStart() == null && r.breakEnd() == null) {
            return;
        }
        if (r.breakStart() == null || r.breakEnd() == null || !r.breakStart().isBefore(r.breakEnd())
                || r.breakStart().isBefore(r.startTime()) || r.breakEnd().isAfter(r.endTime())) {
            throw invalid("Pauza mora imati početak i kraj unutar radnog vremena.");
        }
    }

    private static BusinessException invalid(String message) {
        return BusinessException.invalid("INVALID_WORKING_HOURS", message);
    }
}
