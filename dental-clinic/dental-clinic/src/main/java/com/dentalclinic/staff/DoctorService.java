package com.dentalclinic.staff;

import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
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
                .orElseThrow(DoctorService::notFound);
    }

    /** Serialises changes to this doctor's calendar until the caller's transaction ends. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Doctor lock(Long id) {
        return doctors.findAndLockById(id).orElseThrow(DoctorService::notFound);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Doctor lockActive(Long id) {
        return doctors.findAndLockById(id).filter(Doctor::isEnabled).orElseThrow(DoctorService::notFound);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lockAll() {
        doctors.findAndLockAll();
    }

    private static BusinessException notFound() {
        return BusinessException.notFound("DOCTOR_NOT_FOUND", "Doktor nije pronađen.");
    }
}
