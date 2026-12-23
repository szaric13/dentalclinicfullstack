package com.dentalclinic.review;

import com.dentalclinic.shared.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
class ReviewController {

    private final DoctorReviewService reviewService;

    @PostMapping("/api/reviews/doctors/{doctorId}")
    @ResponseStatus(HttpStatus.CREATED)
    ReviewResponse add(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long doctorId,
                       @Valid @RequestBody ReviewRequest request) {
        return ReviewResponse.from(reviewService.addReview(user.id(), doctorId, request));
    }

    @GetMapping("/api/reviews/doctors/{doctorId}")
    List<ReviewResponse> reviews(@PathVariable Long doctorId) {
        return reviewService.getReviews(doctorId).stream().map(ReviewResponse::from).toList();
    }

    /** 0 when the doctor has no reviews yet. */
    @GetMapping("/api/reviews/doctors/{doctorId}/average")
    double average(@PathVariable Long doctorId) {
        return reviewService.getAverageRating(doctorId);
    }

    /** Lets the site offer a review only for visits that do not have one. */
    @GetMapping("/api/patient/reviewed-appointments")
    List<Long> reviewedAppointments(@AuthenticationPrincipal AuthenticatedUser user) {
        return reviewService.getReviewedAppointmentIds(user.id());
    }
}
