package com.dentalclinic.scheduling;

import com.dentalclinic.shared.error.BusinessException;
import com.dentalclinic.shared.time.ClinicClock;
import com.dentalclinic.staff.DoctorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/** In every method a null {@code doctorId} means the whole clinic. */
@Service
@RequiredArgsConstructor
class TimeOffService {

    private final TimeOffRepository timeOff;
    private final AppointmentRepository appointments;
    private final DoctorService doctorService;
    private final ClinicClock clock;

    @Transactional(readOnly = true)
    List<TimeOffResponse> getUpcoming(Long doctorId) {
        return timeOff.findUpcoming(doctorId, clock.now()).stream().map(TimeOffResponse::from).toList();
    }

    /** Appointments in the period have to be cancelled first, so that no patient is dropped silently. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    TimeOffResponse add(Long doctorId, TimeOffRequest request) {
        if (!request.start().isBefore(request.end()) || !request.end().isAfter(clock.now())) {
            throw BusinessException.invalid("INVALID_TIME_OFF", "Period odsustva nije ispravan.");
        }
        long booked;
        if (doctorId == null) {
            doctorService.lockAll();
            booked = appointments.countActive(request.start(), request.end());
        } else {
            doctorService.lockActive(doctorId);
            booked = appointments.findActiveOfDoctor(doctorId, request.start(), request.end()).size();
        }
        if (booked > 0) {
            throw BusinessException.conflict("TIME_OFF_HAS_APPOINTMENTS",
                    "U tom periodu postoje zakazani termini (" + booked + "). Prvo ih otkažite.");
        }
        return TimeOffResponse.from(timeOff.save(TimeOff.builder().doctorId(doctorId)
                .start(request.start()).end(request.end()).reason(request.reason()).build()));
    }

    @Transactional
    void remove(Long doctorId, Long id) {
        timeOff.delete(timeOff.findById(id)
                .filter(t -> Objects.equals(t.getDoctorId(), doctorId))
                .orElseThrow(() -> BusinessException.notFound("TIME_OFF_NOT_FOUND", "Odsustvo nije pronađeno.")));
    }
}
