package com.dentalclinic.identity;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    /** Locked, so that one token cannot be exchanged twice at the same time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from RefreshToken t where t.tokenHash = :tokenHash")
    Optional<RefreshToken> findAndLock(String tokenHash);

    @Modifying
    @Query("update RefreshToken t set t.revoked = true where t.patient.id = :patientId and t.revoked = false")
    void revokeAllOfPatient(Long patientId);

    @Modifying
    @Query("update RefreshToken t set t.revoked = true where t.doctor.id = :doctorId and t.revoked = false")
    void revokeAllOfDoctor(Long doctorId);

    @Modifying
    @Query("delete from RefreshToken t where t.expiryDate < :before")
    void deleteExpiredBefore(LocalDateTime before);
}
