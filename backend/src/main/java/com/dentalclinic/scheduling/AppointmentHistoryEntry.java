package com.dentalclinic.scheduling;

import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** One change of an appointment, or a reminder of it. Rows are only ever added. */
@Entity
@Table(name = "appointment_history")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
class AppointmentHistoryEntry {

    enum Action { BOOKED, CONFIRMED, RESCHEDULED, CANCELLED, COMPLETED, NO_SHOW, REMINDED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "appointment_id", nullable = false)
    private Long appointmentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20)")
    private Action action;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", columnDefinition = "varchar(20)")
    private AppointmentStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, columnDefinition = "varchar(20)")
    private AppointmentStatus toStatus;

    /** Set only when the appointment was moved. */
    @Column(name = "previous_start")
    private LocalDateTime previousStart;

    @Column(name = "start_date_time", nullable = false)
    private LocalDateTime start;

    /** PATIENT, DOCTOR, ADMIN or SYSTEM. */
    @Column(name = "actor_role", nullable = false)
    private String actorRole;

    @Column(name = "actor_id")
    private Long actorId;

    private String reason;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;
}
