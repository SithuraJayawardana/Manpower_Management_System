package com.labour.placement.service;

import com.labour.placement.dto.ContractResponse;
import com.labour.placement.model.Placement;
import com.labour.placement.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ContractService {
    private final PlacementRepository placements;
    private final RequisitionRepository jobs;
    private final LabourerRepository workers;

    public ContractService(PlacementRepository placements, RequisitionRepository jobs,
                           LabourerRepository workers) {
        this.placements = placements;
        this.jobs = jobs;
        this.workers = workers;
    }

    private ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }

    private Placement find(Long id) {
        return placements.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Contract not found"));
    }

    private boolean companyOwns(String username, Placement p) {
        var user = p.getRequisition().getOrganization().getUser();
        return user != null && username.equals(user.getUsername());
    }

    private boolean workerOwns(String username, Placement p) {
        var user = p.getLabourer().getUser();
        return user != null && username.equals(user.getUsername());
    }

    public List<ContractResponse> mine(String username, String role) {
        List<Placement> records = switch (role) {
            case "COMPANY" -> placements.findByRequisition_Organization_User_UsernameOrderByIdDesc(username);
            case "WORKER" -> placements.findByLabourer_User_UsernameOrderByIdDesc(username);
            case "ADMIN" -> placements.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "id"));
            default -> throw error(HttpStatus.FORBIDDEN, "Role not allowed");
        };
        return records.stream().map(ContractResponse::from).toList();
    }

    public ContractResponse detail(String username, String role, Long id) {
        Placement p = find(id);
        boolean allowed = switch (role) {
            case "COMPANY" -> companyOwns(username, p);
            case "WORKER" -> workerOwns(username, p);
            case "ADMIN" -> true;
            default -> false;
        };
        if (!allowed) throw error(HttpStatus.FORBIDDEN, "Not your contract");
        return ContractResponse.from(p);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ContractResponse complete(String username, Long id) {
        return finish(username, id, true);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ContractResponse terminate(String username, Long id) {
        return finish(username, id, false);
    }

    private ContractResponse finish(String username, Long id, boolean complete) {
        Long jobId = placements.jobId(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Contract not found"));
        // Match recruitment lock order: job, then worker. Serialize status decisions for a job.
        var job = jobs.lockById(jobId).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Job not found"));
        Placement p = find(id);
        if (!companyOwns(username, p)) throw error(HttpStatus.FORBIDDEN, "Not your contract");
        if (!"ACTIVE".equals(p.getStatus())) throw error(HttpStatus.CONFLICT, "Contract is no longer active");
        if (complete && LocalDate.now(ZoneId.of("Asia/Colombo")).isBefore(p.getEndDate()))
            throw error(HttpStatus.CONFLICT, "Contract end date has not been reached");
        var worker = workers.lockById(p.getLabourer().getId())
            .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Worker not found"));
        p.setStatus(complete ? "COMPLETED" : "TERMINATED");
        placements.saveAndFlush(p);
        if (!placements.existsByLabourer_IdAndStatus(worker.getId(), "ACTIVE") && "ASSIGNED".equals(worker.getStatus()))
            worker.setStatus("AVAILABLE");
        // Completed contracts count as fulfilled work; terminated contracts do not.
        // Existing recruitment rejects jobs whose start date is already past.
        long filled = placements.countByRequisition_IdAndStatus(jobId, "ACTIVE")
                    + placements.countByRequisition_IdAndStatus(jobId, "COMPLETED");
        if (!"CANCELLED".equals(job.getStatus())) {
            job.setStatus(filled >= job.getRequiredCount() ? "FULFILLED" : filled > 0 ? "PARTIALLY_FILLED" : "OPEN");
        }
        return ContractResponse.from(p);
    }
}
