package com.dentalclinic.scheduling;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface DoctorWorkingHoursRepository extends JpaRepository<DoctorWorkingHours, Long> {

    Optional<DoctorWorkingHours> findByDoctorIdAndDayOfWeek(Long doctorId, int dayOfWeek);

    List<DoctorWorkingHours> findByDoctorIdOrderByDayOfWeek(Long doctorId);
}
