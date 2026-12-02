package com.labour.placement.dto;
import java.math.BigDecimal;
public record AttendanceSummary(Long contractId, long recordedDays, long presentDays, long halfDays,
    long absentDays, BigDecimal totalHours, BigDecimal agreedDailyWage, BigDecimal earnedWages) {}
