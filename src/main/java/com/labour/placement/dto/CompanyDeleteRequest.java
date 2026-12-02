package com.labour.placement.dto;
import jakarta.validation.constraints.*;
public record CompanyDeleteRequest(@NotBlank @Size(max=72) String password) {}
