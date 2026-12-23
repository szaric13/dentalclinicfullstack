package com.dentalclinic.catalog;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * @param price          whole dinars, or null if the site should say "on request"
 * @param specialization doctors who have it perform the service
 * @param active         whether it can be booked; appointments that exist already are not affected
 */
record ServiceRequest(
        @NotBlank(message = "Naziv je obavezan") @Size(max = 255, message = "Naziv je predugačak") String name,
        @Size(max = 1000, message = "Opis može imati najviše 1000 karaktera") String description,
        @NotNull(message = "Trajanje je obavezno")
        @Min(value = 5, message = "Trajanje mora biti najmanje 5 minuta")
        @Max(value = 480, message = "Trajanje može biti najviše 480 minuta") Integer durationMinutes,
        @PositiveOrZero(message = "Cena ne može biti negativna")
        @Digits(integer = 8, fraction = 0, message = "Cena mora biti ceo broj dinara, do 8 cifara") BigDecimal price,
        @NotBlank(message = "Oblast je obavezna") @Size(max = 255, message = "Oblast je predugačka")
        String specialization,
        @NotNull(message = "Nedostaje podatak da li se usluga zakazuje") Boolean active) {
}
