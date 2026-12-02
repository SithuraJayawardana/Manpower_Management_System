package com.labour.placement.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record AttendanceRequest(@NotNull LocalDate workDate,
    @NotBlank @Pattern(regexp="PRESENT|HALF_DAY|ABSENT") String status,
    @NotNull @DecimalMin("0.0") @DecimalMax("24.0") @Digits(integer=2,fraction=1) BigDecimal hoursWorked,
    @Size(max=255) String remarks) {}
