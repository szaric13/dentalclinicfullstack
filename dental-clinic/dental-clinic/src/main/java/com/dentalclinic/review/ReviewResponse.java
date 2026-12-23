package com.dentalclinic.review;

import java.time.LocalDateTime;

/** Public, therefore anonymous: a review must not reveal who is a patient of the clinic. */
record ReviewResponse(Long id, Integer rating, String comment, LocalDateTime createdAt) {

    static ReviewResponse from(DoctorReview r) {
        return new ReviewResponse(r.getId(), r.getRating(), r.getComment(), r.getCreatedAt());
    }
}
