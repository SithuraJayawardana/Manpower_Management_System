package com.labour.placement.dto;
import jakarta.validation.constraints.*;
public record WorkerProfileRequest(
    @NotBlank @Size(max=100) String fullName,
    @NotBlank @Size(max=20) String phone,
    @Size(max=2000) String address
) {}
