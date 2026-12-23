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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reviews/doctors/{doctorId}")
@RequiredArgsConstructor
class ReviewController {

    private final DoctorReviewService reviewService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ReviewResponse add(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long doctorId,
                       @Valid @RequestBody ReviewRequest request) {
        return ReviewResponse.from(reviewService.addReview(user.id(), doctorId, request));
    }

    @GetMapping
    List<ReviewResponse> reviews(@PathVariable Long doctorId) {
        return reviewService.getReviews(doctorId).stream().map(ReviewResponse::from).toList();
    }

    /** 0 when the doctor has no reviews yet. */
    @GetMapping("/average")
    double average(@PathVariable Long doctorId) {
        return reviewService.getAverageRating(doctorId);
    }
}
