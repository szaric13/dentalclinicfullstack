package com.dentalclinic.staff;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NurseRepository extends JpaRepository<Nurse, Long> {
    List<Nurse> findByDeletedFalseAndActiveTrue();
}