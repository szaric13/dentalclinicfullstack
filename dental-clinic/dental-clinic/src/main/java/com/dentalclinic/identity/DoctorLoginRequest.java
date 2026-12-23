package com.dentalclinic.identity;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DoctorLoginRequest {
    @NotBlank @Email
    private String email;

    @NotBlank
    private String password;
}