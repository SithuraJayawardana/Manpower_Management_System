package com.labour.placement.dto;
import jakarta.validation.constraints.*;
public record CompanyRegistration(
    @NotBlank @Pattern(regexp="[A-Za-z0-9_.-]{3,50}") String username,
    @NotBlank @Size(min=8,max=72) String password,
    @NotBlank @Size(max=120) String orgName,
    @NotBlank @Size(max=100) String contactPerson,
    @NotBlank @Email @Size(max=100) String email,
    @NotBlank @Size(max=20) String phone,
    @Size(max=2000) String address
) {}
