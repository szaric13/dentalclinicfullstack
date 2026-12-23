package com.dentalclinic.review;

import com.dentalclinic.patient.Patient;
import com.dentalclinic.patient.PatientService;
import com.dentalclinic.scheduling.Appointment;
import com.dentalclinic.scheduling.AppointmentService;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.staff.DoctorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorReviewService {

    private final DoctorReviewRepository reviewRepository;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;

    @Transactional
    public DoctorReview addReview(Long patientId, Long doctorId, Long appointmentId, int rating, String comment) {
        Patient patient = patientService.getById(patientId);
        Doctor doctor = doctorService.getById(doctorId);
        Appointment appointment = appointmentService.getAppointmentById(appointmentId);

        DoctorReview review = DoctorReview.builder()
                .patient(patient)
                .doctor(doctor)
                .appointment(appointment)
                .rating(rating)
                .comment(comment)
                .build();
        return reviewRepository.save(review);
    }

    public List<DoctorReview> getReviewsForDoctor(Long doctorId) {
        return reviewRepository.findByDoctorId(doctorId);
    }

    public Double getAverageRatingForDoctor(Long doctorId) {
        return reviewRepository.averageRatingByDoctorId(doctorId);
    }
}