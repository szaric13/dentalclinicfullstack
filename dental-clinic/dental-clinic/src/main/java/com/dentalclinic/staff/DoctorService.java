package com.dentalclinic.staff;

import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DoctorService {

    private final DoctorRepository doctors;

    public Optional<Doctor> findByEmail(String email) {
        return doctors.findByEmail(email);
    }

    public List<Doctor> getActiveDoctors() {
        return doctors.findByDeletedFalseAndActiveTrue();
    }

    public Doctor getActive(Long id) {
        return doctors.findById(id)
                .filter(Doctor::isEnabled)
                .orElseThrow(() -> BusinessException.notFound("DOCTOR_NOT_FOUND", "Doktor nije pronađen."));
    }
}
