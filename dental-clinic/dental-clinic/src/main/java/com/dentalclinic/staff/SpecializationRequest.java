package com.dentalclinic.staff;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param specialization comma-separated if there are several; decides which services the doctor performs */
record SpecializationRequest(
        @NotBlank(message = "Specijalizacija je obavezna")
        @Size(max = 255, message = "Specijalizacija je predugačka") String specialization) {
}
