package com.labour.placement.dto;
import jakarta.validation.constraints.*;
public record WorkerSkillRequest(@NotNull @Positive Long skillId) {}
