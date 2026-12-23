package com.dentalclinic.review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

interface DoctorReviewRepository extends JpaRepository<DoctorReview, Long> {

    List<DoctorReview> findByDoctorIdOrderByCreatedAtDesc(Long doctorId);

    boolean existsByAppointmentId(Long appointmentId);

    @Query("SELECT r.appointment.id FROM DoctorReview r WHERE r.patient.id = :patientId AND r.appointment IS NOT NULL")
    List<Long> findReviewedAppointmentIds(Long patientId);

    @Query("SELECT AVG(r.rating) FROM DoctorReview r WHERE r.doctor.id = :doctorId")
    Double averageRating(Long doctorId);
}
