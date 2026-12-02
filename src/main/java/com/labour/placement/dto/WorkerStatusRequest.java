package com.labour.placement.dto;
import jakarta.validation.constraints.*;
public record WorkerStatusRequest(@NotBlank @Pattern(regexp="AVAILABLE|INACTIVE") String status) {}
