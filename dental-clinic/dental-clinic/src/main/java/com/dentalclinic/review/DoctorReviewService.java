package com.dentalclinic.review;

import com.dentalclinic.scheduling.Appointment;
import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import com.dentalclinic.scheduling.AppointmentService;
import com.dentalclinic.shared.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
class DoctorReviewService {

    private final DoctorReviewRepository reviews;
    private final AppointmentService appointmentService;

    /** A patient may review a doctor once per visit, and only after the visit took place. */
    @Transactional
    DoctorReview addReview(Long patientId, Long doctorId, ReviewRequest request) {
        Appointment appointment = appointmentService.getForPatient(request.appointmentId(), patientId);
        if (!appointment.getDoctor().getId().equals(doctorId)) {
            throw BusinessException.invalid("REVIEW_WRONG_DOCTOR", "Termin nije bio kod ovog doktora.");
        }
        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw BusinessException.conflict("REVIEW_VISIT_NOT_COMPLETED", "Ocena je moguća tek nakon završenog termina.");
        }
        if (reviews.existsByAppointmentId(appointment.getId())) {
            throw BusinessException.conflict("REVIEW_ALREADY_EXISTS", "Već ste ocenili ovaj termin.");
        }
        return reviews.save(DoctorReview.builder()
                .patient(appointment.getPatient())
                .doctor(appointment.getDoctor())
                .appointment(appointment)
                .rating(request.rating())
                .comment(request.comment())
                .build());
    }

    @Transactional(readOnly = true)
    List<DoctorReview> getReviews(Long doctorId) {
        return reviews.findByDoctorIdOrderByCreatedAtDesc(doctorId);
    }

    @Transactional(readOnly = true)
    List<Long> getReviewedAppointmentIds(Long patientId) {
        return reviews.findReviewedAppointmentIds(patientId);
    }

    @Transactional(readOnly = true)
    double getAverageRating(Long doctorId) {
        Double average = reviews.averageRating(doctorId);
        return average == null ? 0 : average;
    }
}
