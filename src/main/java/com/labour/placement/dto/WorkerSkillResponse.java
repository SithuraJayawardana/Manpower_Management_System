package com.labour.placement.dto;
import com.labour.placement.model.Skill;
public record WorkerSkillResponse(Long id, String skillName, String category) {
    public static WorkerSkillResponse from(Skill s) {
        return new WorkerSkillResponse(s.getId(), s.getSkillName(), s.getCategory());
    }
}
