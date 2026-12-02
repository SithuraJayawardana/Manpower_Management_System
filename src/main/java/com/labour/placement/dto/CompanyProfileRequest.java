package com.labour.placement.dto;
import jakarta.validation.constraints.*;
public record CompanyProfileRequest(
    @NotBlank @Size(max=120) String orgName,
    @NotBlank @Size(max=100) String contactPerson,
    @NotBlank @Email @Size(max=100) String email,
    @NotBlank @Size(max=20) String phone,
    @Size(max=2000) String address
) {}
