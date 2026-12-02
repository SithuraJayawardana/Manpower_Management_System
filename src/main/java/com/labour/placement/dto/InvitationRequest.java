package com.labour.placement.dto;
import jakarta.validation.constraints.*;
public record InvitationRequest(@NotNull @Positive Long workerId, @Size(max=500) String message) {}
