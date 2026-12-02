package com.labour.placement.dto;

import com.labour.placement.model.Placement;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ContractResponse(Long id, Long jobId, Long workerId, String workerName,
                               Long organizationId, String orgName, String skillName,
                               LocalDate startDate, LocalDate endDate,
                               BigDecimal agreedDailyWage, String status, LocalDateTime createdAt) {
    public static ContractResponse from(Placement p) {
        var job = p.getRequisition();
        return new ContractResponse(p.getId(), job.getId(), p.getLabourer().getId(),
            p.getLabourer().getFullName(), job.getOrganization().getId(),
            job.getOrganization().getOrgName(), job.getSkill().getSkillName(),
            p.getStartDate(), p.getEndDate(), p.getAgreedDailyWage(), p.getStatus(), p.getCreatedAt());
    }
}
