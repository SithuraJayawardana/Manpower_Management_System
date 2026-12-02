package com.labour.placement.controller;

import com.labour.placement.dto.CompanyProfileResponse;
import com.labour.placement.dto.JobResponse;
import com.labour.placement.repository.ClientOrganizationRepository;
import com.labour.placement.repository.RequisitionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Transactional(readOnly = true)
public class AdminController {
    private final ClientOrganizationRepository companies;
    private final RequisitionRepository jobs;
    public AdminController(ClientOrganizationRepository companies, RequisitionRepository jobs) {
        this.companies = companies;
        this.jobs = jobs;
    }
    @GetMapping("/companies")
    public List<CompanyProfileResponse> companies() {
        return companies.findAll(Sort.by(Sort.Direction.DESC, "id")).stream().map(CompanyProfileResponse::from).toList();
    }
    @GetMapping("/jobs")
    public List<JobResponse> jobs() {
        return jobs.findAll(Sort.by(Sort.Direction.DESC, "id")).stream().map(JobResponse::from).toList();
    }
}
