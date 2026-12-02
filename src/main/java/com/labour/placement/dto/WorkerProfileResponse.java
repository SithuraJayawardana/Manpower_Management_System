package com.labour.placement.dto;
import com.labour.placement.model.Labourer;
import java.util.List;
public record WorkerProfileResponse(Long id, String fullName, String nicOrId, String phone,
    String address, String status, List<WorkerSkillResponse> skills) {
    public static WorkerProfileResponse from(Labourer w) {
        return new WorkerProfileResponse(w.getId(), w.getFullName(), w.getNicOrId(), w.getPhone(),
            w.getAddress(), w.getStatus(), WorkerSummary.from(w).skills());
    }
}
