package com.dentalclinic.scheduling;

import jakarta.validation.constraints.Size;

record CancellationRequest(@Size(max = 255, message = "Razlog može imati najviše 255 karaktera") String reason) {
}
