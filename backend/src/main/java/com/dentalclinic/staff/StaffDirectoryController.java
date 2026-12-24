package com.dentalclinic.staff;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The public "our team" pages. */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
class StaffDirectoryController {

    private final DoctorService doctorService;
    private final NurseService nurseService;

    @GetMapping("/doctors")
    List<DoctorResponse> doctors() {
        return doctorService.getActiveDoctors().stream().map(DoctorResponse::from).toList();
    }

    @GetMapping("/nurses")
    List<NurseResponse> nurses() {
        return nurseService.getActiveNurses().stream().map(NurseResponse::from).toList();
    }

    @GetMapping("/nurses/{id}")
    NurseResponse nurse(@PathVariable Long id) {
        return NurseResponse.from(nurseService.getActive(id));
    }
}
