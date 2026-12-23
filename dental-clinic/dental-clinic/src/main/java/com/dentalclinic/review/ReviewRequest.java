package com.dentalclinic.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record ReviewRequest(
        @NotNull(message = "Termin je obavezan") Long appointmentId,
        @NotNull(message = "Ocena je obavezna")
        @Min(value = 1, message = "Ocena mora biti od 1 do 5")
        @Max(value = 5, message = "Ocena mora biti od 1 do 5") Integer rating,
        @Size(max = 2000, message = "Komentar može imati najviše 2000 karaktera") String comment) {
}
