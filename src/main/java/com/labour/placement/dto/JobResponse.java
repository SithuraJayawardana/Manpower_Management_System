package com.labour.placement.dto;
import com.labour.placement.model.Requisition;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
public record JobResponse(Long id, Long organizationId, String orgName, Long skillId,
    String skillName, Integer requiredCount, LocalDate startDate, LocalDate endDate,
    BigDecimal offeredDailyRate, String status, String notes, LocalDateTime createdAt) {
    public static JobResponse from(Requisition j) {
        return new JobResponse(j.getId(), j.getOrganization().getId(), j.getOrganization().getOrgName(),
            j.getSkill().getId(), j.getSkill().getSkillName(), j.getRequiredCount(), j.getStartDate(),
            j.getEndDate(), j.getOfferedDailyRate(), j.getStatus(), j.getNotes(), j.getCreatedAt());
    }
}
