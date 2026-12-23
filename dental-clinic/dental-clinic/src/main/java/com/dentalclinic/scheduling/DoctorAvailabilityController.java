package com.dentalclinic.scheduling;

import com.dentalclinic.shared.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Weekly hours and absences of the signed-in doctor. */
@RestController
@RequestMapping("/api/doctor")
@RequiredArgsConstructor
class DoctorAvailabilityController {

    private final WorkingHoursService workingHoursService;
    private final TimeOffService timeOffService;

    @GetMapping("/working-hours")
    List<WorkingHoursResponse> workingHours(@AuthenticationPrincipal AuthenticatedUser user) {
        return workingHoursService.get(user.id());
    }

    @PutMapping("/working-hours")
    WorkingHoursResponse setWorkingHours(@AuthenticationPrincipal AuthenticatedUser user,
                                         @Valid @RequestBody WorkingHoursRequest request) {
        return workingHoursService.set(user.id(), request);
    }

    @DeleteMapping("/working-hours/{dayOfWeek}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeWorkingHours(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable int dayOfWeek) {
        workingHoursService.remove(user.id(), dayOfWeek);
    }

    @GetMapping("/time-off")
    List<TimeOffResponse> timeOff(@AuthenticationPrincipal AuthenticatedUser user) {
        return timeOffService.getUpcoming(user.id());
    }

    @PostMapping("/time-off")
    @ResponseStatus(HttpStatus.CREATED)
    TimeOffResponse addTimeOff(@AuthenticationPrincipal AuthenticatedUser user,
                               @Valid @RequestBody TimeOffRequest request) {
        return timeOffService.add(user.id(), request);
    }

    @DeleteMapping("/time-off/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeTimeOff(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        timeOffService.remove(user.id(), id);
    }
}
