package com.dentalclinic.identity;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from PasswordResetToken t where t.tokenHash = :tokenHash")
    Optional<PasswordResetToken> findAndLock(String tokenHash);

    @Modifying
    @Query("update PasswordResetToken t set t.used = true where t.patient.id = :patientId")
    void invalidateAllOfPatient(Long patientId);

    @Modifying
    @Query("update PasswordResetToken t set t.used = true where t.doctor.id = :doctorId")
    void invalidateAllOfDoctor(Long doctorId);

    @Modifying
    @Query("delete from PasswordResetToken t where t.expiryDate < :before")
    void deleteExpiredBefore(LocalDateTime before);
}
