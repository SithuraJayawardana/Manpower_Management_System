package com.labour.placement.dto;
import com.labour.placement.model.AttendanceLog;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record AttendanceResponse(Long id, Long contractId, LocalDate workDate, String status,
    BigDecimal hoursWorked, String remarks, LocalDateTime loggedAt, BigDecimal earnedWage) {
    public static AttendanceResponse from(AttendanceLog a) {
        BigDecimal factor = switch (a.getStatus()) {
            case "PRESENT" -> BigDecimal.ONE;
            case "HALF_DAY" -> new BigDecimal("0.5");
            case "ABSENT" -> BigDecimal.ZERO;
            default -> throw new IllegalStateException("Unknown attendance status");
        };
        return new AttendanceResponse(a.getId(), a.getPlacement().getId(), a.getWorkDate(), a.getStatus(),
            a.getHoursWorked(), a.getRemarks(), a.getLoggedAt(),
            a.getPlacement().getAgreedDailyWage().multiply(factor).setScale(2, java.math.RoundingMode.HALF_UP));
    }
}
