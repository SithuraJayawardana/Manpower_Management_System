package com.labour.placement.dto;
import com.labour.placement.model.Labourer;
import java.util.Comparator;
import java.util.List;
public record WorkerSummary(Long id, String fullName, String status, List<WorkerSkillResponse> skills) {
    public static WorkerSummary from(Labourer w) {
        return new WorkerSummary(w.getId(), w.getFullName(), w.getStatus(),
            w.getSkills().stream().map(WorkerSkillResponse::from).sorted(Comparator.comparing(WorkerSkillResponse::id)).toList());
    }
}
