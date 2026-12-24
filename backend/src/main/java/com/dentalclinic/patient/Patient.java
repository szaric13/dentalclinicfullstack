package com.dentalclinic.patient;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "patients")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String phone;

    @Column(nullable = false)
    private String password;

    @Column(name = "first_name", length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    /** Null for patients whom the clinic entered by phone number only. */
    @Column(unique = true)
    private String email;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(nullable = false)
    private Boolean active = false;

    @Column(nullable = false)
    private Boolean deleted = false;

    @Column(name = "email_verified")
    private Boolean emailVerified = false;

    /** Only for accounts from when codes were sent by SMS. */
    @Column(name = "phone_verified")
    private Boolean phoneVerified = false;

    /** A bcrypt hash of the code that was sent. These columns are named after the phone, where codes used to go. */
    @Column(name = "phone_verification_code")
    private String verificationCode;

    @Column(name = "phone_verification_code_expiry")
    private LocalDateTime verificationCodeExpiry;

    /** Wrong guesses of the current code. */
    @Column(name = "phone_code_attempts", nullable = false)
    private int verificationCodeAttempts;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public String getFullName() {
        return firstName + " " + lastName;
    }

    /** Whoever signs in has proven that a message to them arrives. */
    public boolean isVerified() {
        return Boolean.TRUE.equals(emailVerified) || Boolean.TRUE.equals(phoneVerified);
    }

    /** Can sign in. While no email could be sent, accounts were opened without a code; walk-ins have no password. */
    public boolean hasAccount() {
        return isVerified() || (active && !password.isBlank());
    }

    /** Somebody filled in the form but never entered the code. Patients entered by the clinic are active at once. */
    public boolean isUnfinishedRegistration() {
        return !isVerified() && !active;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now(ZoneOffset.UTC);
        updatedAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}