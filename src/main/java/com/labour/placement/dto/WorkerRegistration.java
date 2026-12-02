package com.labour.placement.dto;
import jakarta.validation.constraints.*;
public record WorkerRegistration(
    @NotBlank @Pattern(regexp="[A-Za-z0-9_.-]{3,50}") String username,
    @NotBlank @Size(min=8,max=72) String password,
    @NotBlank @Size(max=100) String fullName,
    @NotBlank @Size(max=30) String nicOrId,
    @NotBlank @Size(max=20) String phone,
    @Size(max=2000) String address
) {}
