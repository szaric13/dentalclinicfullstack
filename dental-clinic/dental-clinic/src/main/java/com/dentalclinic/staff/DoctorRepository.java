package com.dentalclinic.staff;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Doctor d where d.id = :id")
    Optional<Doctor> findAndLockById(Long id);

    /** In id order, so that two callers cannot deadlock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Doctor d order by d.id")
    List<Doctor> findAndLockAll();

    Optional<Doctor> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);

    List<Doctor> findByDeletedFalseAndActiveTrueOrderById();

    List<Doctor> findByDeletedFalseOrderById();
}