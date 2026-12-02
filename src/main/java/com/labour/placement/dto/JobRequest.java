package com.labour.placement.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.math.BigDecimal;
public record JobRequest(
    @NotNull @Positive Long skillId,
    @NotNull @Min(1) @Max(10000) Integer requiredCount,
    @NotNull LocalDate startDate,
    @NotNull LocalDate endDate,
    @NotNull @DecimalMin("0.01") @Digits(integer=8, fraction=2) BigDecimal offeredDailyRate,
    @NotBlank @Size(max=2000) String notes
) {}
