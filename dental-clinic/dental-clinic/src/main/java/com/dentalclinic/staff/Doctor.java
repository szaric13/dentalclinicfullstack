package com.dentalclinic.staff;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;

@Entity
@Table(name = "doctors")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    private String specialization;

    @Column(length = 20)
    private String phone;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(nullable = false)
    private Boolean deleted = false;

    @Column(nullable = false)
    private boolean admin;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(columnDefinition = "TEXT")
    private String bio;

    private String education;

    private String expertise;

    @Column(name = "years_of_experience")
    private Integer yearsOfExperience;

    @Column(name = "working_hours", columnDefinition = "TEXT")
    private String workingHours;

    private String instagram;

    @Column(name = "phone_office")
    private String phoneOffice;

    @Column(name = "profile_image")
    private String profileImage;


    public boolean isEnabled() {
        return active && !deleted;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    /** Whether this doctor's specializations, a comma-separated list, cover the given one. */
    public boolean covers(String requiredSpecialization) {
        if (specialization == null || requiredSpecialization == null) {
            return false;
        }
        return Arrays.stream(specialization.split(","))
                .anyMatch(own -> own.trim().equalsIgnoreCase(requiredSpecialization.trim()));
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