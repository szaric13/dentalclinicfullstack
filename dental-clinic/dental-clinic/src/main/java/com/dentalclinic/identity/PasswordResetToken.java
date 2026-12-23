package com.dentalclinic.identity;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.staff.Doctor;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Belongs to either a patient or a doctor. Times are UTC. */
@Entity
@Table(name = "password_reset_tokens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id")
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id")
    private Doctor doctor;

    /** SHA-256 of the token that was sent by email. */
    @Column(name = "token", nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "expiry_date", nullable = false)
    private LocalDateTime expiryDate;

    @Column(nullable = false)
    private Boolean used = false;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    PasswordResetToken(Patient patient, Doctor doctor, String tokenHash, LocalDateTime now, LocalDateTime expiryDate) {
        this.patient = patient;
        this.doctor = doctor;
        this.tokenHash = tokenHash;
        this.createdAt = now;
        this.expiryDate = expiryDate;
    }

    boolean isUsable(LocalDateTime now) {
        return !used && expiryDate.isAfter(now);
    }
}
