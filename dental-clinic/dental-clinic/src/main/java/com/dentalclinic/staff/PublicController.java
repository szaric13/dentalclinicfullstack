package com.dentalclinic.staff;

import com.dentalclinic.catalog.DentalService;
import com.dentalclinic.catalog.ServiceCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final DoctorService doctorService;
    private final ServiceCatalogService serviceCatalogService;
    private final NurseService nurseService;

    @GetMapping("/doctors")
    public List<Doctor> getDoctors() {
        return doctorService.getAllDoctors();
    }

    @GetMapping("/services")
    public List<DentalService> getServices() {
        return serviceCatalogService.getAvailableServices();
    }

    @GetMapping("/nurses")
    public ResponseEntity<List<Nurse>> getNurses() {
        return ResponseEntity.ok(nurseService.getAllActiveNurses());
    }

    @GetMapping("/nurses/{id}")
    public ResponseEntity<Nurse> getNurse(@PathVariable Long id) {
        return ResponseEntity.ok(nurseService.getById(id));
    }
}