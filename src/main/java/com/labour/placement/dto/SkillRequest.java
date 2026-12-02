package com.labour.placement.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record SkillRequest(
    @NotBlank @Size(max = 50) String skillName,
    @Size(max = 50) String category,
    @Size(max = 255) String description,
    @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal standardDailyRate
) {}
