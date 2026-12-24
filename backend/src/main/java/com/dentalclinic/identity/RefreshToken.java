package com.dentalclinic.identity;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.staff.Doctor;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** One signed-in device of a patient or a doctor. Times are UTC. */
@Entity
@Table(name = "refresh_tokens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id")
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id")
    private Doctor doctor;

    /** SHA-256 of the token; the token itself is known only to the client. */
    @Column(name = "token", nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "expiry_date", nullable = false)
    private LocalDateTime expiryDate;

    @Column(nullable = false)
    private Boolean revoked = false;

    /** Set only if the token was exchanged for a new one, not when the user signed out. */
    @Column(name = "rotated_at")
    private LocalDateTime rotatedAt;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    RefreshToken(Patient patient, Doctor doctor, String tokenHash, LocalDateTime now, LocalDateTime expiryDate) {
        this.patient = patient;
        this.doctor = doctor;
        this.tokenHash = tokenHash;
        this.createdAt = now;
        this.expiryDate = expiryDate;
    }

    void rotate(LocalDateTime now) {
        revoked = true;
        rotatedAt = now;
    }

    void revoke() {
        revoked = true;
    }
}
