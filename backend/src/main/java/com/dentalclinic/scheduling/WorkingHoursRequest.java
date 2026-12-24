package com.dentalclinic.scheduling;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

/** @param dayOfWeek 1 is Monday; the clinic is closed on Sundays */
record WorkingHoursRequest(
        @NotNull(message = "Dan je obavezan")
        @Min(value = 1, message = "Radno vreme se unosi za ponedeljak–subotu (1–6)")
        @Max(value = 6, message = "Radno vreme se unosi za ponedeljak–subotu (1–6)") Integer dayOfWeek,
        @NotNull(message = "Početak radnog vremena je obavezan") LocalTime startTime,
        @NotNull(message = "Kraj radnog vremena je obavezan") LocalTime endTime,
        LocalTime breakStart,
        LocalTime breakEnd) {
}
