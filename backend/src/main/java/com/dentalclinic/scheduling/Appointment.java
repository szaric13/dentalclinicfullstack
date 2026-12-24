package com.dentalclinic.scheduling;

import com.dentalclinic.catalog.DentalService;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.shared.error.BusinessException;
import com.dentalclinic.staff.Doctor;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Start and end are clinic wall-clock times. Status changes only through the methods below. */
@Entity
@Table(name = "appointments")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Appointment {

    public enum AppointmentStatus {
        SCHEDULED, CONFIRMED, CANCELLED, COMPLETED, NO_SHOW;

        /** Active appointments occupy the doctor's time. */
        public boolean isActive() {
            return this == SCHEDULED || this == CONFIRMED;
        }

        boolean canBecome(AppointmentStatus next) {
            return switch (this) {
                case SCHEDULED -> next != SCHEDULED;
                case CONFIRMED -> next == CANCELLED || next == COMPLETED || next == NO_SHOW;
                // Completion is automatic, so the doctor must be able to correct it.
                case COMPLETED -> next == NO_SHOW;
                case CANCELLED, NO_SHOW -> false;
            };
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", nullable = false)
    private DentalService service;

    @Column(name = "patient_notes", length = 500)
    private String patientNotes;

    @Column(name = "start_date_time", nullable = false)
    private LocalDateTime startDateTime;

    @Column(name = "end_date_time", nullable = false)
    private LocalDateTime endDateTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppointmentStatus status;

    @Column(name = "cancellation_reason")
    private String cancellationReason;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    void confirm(LocalDateTime now) {
        if (!startDateTime.isAfter(now)) {
            throw BusinessException.conflict("APPOINTMENT_IN_PAST", "Vreme termina je već prošlo.");
        }
        changeStatus(AppointmentStatus.CONFIRMED);
    }

    void cancel(String reason) {
        changeStatus(AppointmentStatus.CANCELLED);
        cancellationReason = reason;
    }

    /** The doctor has to confirm the new time, so the appointment goes back to SCHEDULED. */
    void moveTo(LocalDateTime newStart) {
        requireActive();
        startDateTime = newStart;
        endDateTime = newStart.plusMinutes(service.getDurationMinutes());
        status = AppointmentStatus.SCHEDULED;
    }

    void complete() {
        changeStatus(AppointmentStatus.COMPLETED);
    }

    void markNoShow(LocalDateTime now) {
        if (startDateTime.isAfter(now)) {
            throw BusinessException.conflict("APPOINTMENT_NOT_STARTED", "Termin još nije počeo.");
        }
        changeStatus(AppointmentStatus.NO_SHOW);
    }

    void requireActive() {
        if (!status.isActive()) {
            throw BusinessException.conflict("APPOINTMENT_NOT_ACTIVE", "Termin nije aktivan.");
        }
    }

    private void changeStatus(AppointmentStatus next) {
        if (!status.canBecome(next)) {
            throw BusinessException.conflict("APPOINTMENT_STATUS_CONFLICT",
                    "Ova izmena nije moguća u trenutnom statusu termina.");
        }
        status = next;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now(ZoneOffset.UTC);
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
