package com.labour.placement.dto;
import com.labour.placement.model.JobApplication;
import java.time.LocalDateTime;
public record ApplicationResponse(Long id, Long jobId, Long workerId, String workerName, String orgName, String skillName, String status, String source, String message, LocalDateTime createdAt, LocalDateTime decidedAt) {
    public static ApplicationResponse from(JobApplication a){return new ApplicationResponse(a.getId(),a.getRequisition().getId(),a.getLabourer().getId(),a.getLabourer().getFullName(),a.getRequisition().getOrganization().getOrgName(),a.getRequisition().getSkill().getSkillName(),a.getStatus(),a.getSource(),a.getMessage(),a.getCreatedAt(),a.getDecidedAt());}
}
