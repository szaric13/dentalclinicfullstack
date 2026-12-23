package com.dentalclinic.scheduling;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

record RescheduleRequest(@NotNull(message = "Novi datum i vreme su obavezni") LocalDateTime newStartDateTime) {
}
