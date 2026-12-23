package com.dentalclinic.scheduling;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

record TimeOffRequest(
        @NotNull(message = "Početak je obavezan") LocalDateTime start,
        @NotNull(message = "Kraj je obavezan") LocalDateTime end,
        @Size(max = 255, message = "Razlog može imati najviše 255 karaktera") String reason) {
}
