package com.labour.placement.dto;
import jakarta.validation.constraints.*;
public record WorkerDeleteRequest(@NotBlank @Size(max=72) String password) {}
