package com.labour.placement.service;
import com.labour.placement.dto.*;
import com.labour.placement.model.*;
import com.labour.placement.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@Transactional(readOnly=true)
public class JobService {
    private final RequisitionRepository jobs;
    private final ClientOrganizationRepository companies;
    private final SkillRepository skills;
    private final PlacementRepository placements;
    private final JobApplicationRepository applications;
    public JobService(RequisitionRepository jobs, ClientOrganizationRepository companies,
                      SkillRepository skills, PlacementRepository placements, JobApplicationRepository applications) {
        this.jobs=jobs; this.companies=companies; this.skills=skills; this.placements=placements; this.applications=applications;
    }
    private LocalDate today() { return LocalDate.now(ZoneId.of("Asia/Colombo")); }
    private ClientOrganization company(String username) {
        return companies.findByUser_Username(username).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND,"Company profile not found"));
    }
    private Requisition find(Long id) {
        return jobs.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Job not found"));
    }
    private Requisition owned(String username, Long id) {
        Requisition j=jobs.lockById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Job not found"));
        if(!j.getOrganization().getId().equals(company(username).getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Not your job");
        return j;
    }
    private boolean visible(Requisition j) {
        return List.of("OPEN","PARTIALLY_FILLED").contains(j.getStatus()) && !j.getStartDate().isBefore(today());
    }
    public List<JobResponse> browse(Long skillId) {
        return jobs.findByStatusInAndStartDateGreaterThanEqualOrderByIdDesc(List.of("OPEN","PARTIALLY_FILLED"),today())
            .stream().filter(j -> skillId==null || j.getSkill().getId().equals(skillId)).map(JobResponse::from).toList();
    }
    public List<JobResponse> mine(String username) {
        return jobs.findByOrganization_IdOrderByIdDesc(company(username).getId()).stream().map(JobResponse::from).toList();
    }
    public JobResponse detail(String username, boolean companyRole, boolean admin, Long id) {
        Requisition j=find(id);
        if(!visible(j) && !admin && !(companyRole && j.getOrganization().getId().equals(company(username).getId())))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Job not found");
        return JobResponse.from(j);
    }
    private void apply(Requisition j, JobRequest r) {
        if(r.startDate().isBefore(today()) || r.endDate().isBefore(r.startDate()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid contract dates");
        Skill skill=skills.findById(r.skillId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Skill not found"));
        j.setSkill(skill); j.setRequiredCount(r.requiredCount()); j.setStartDate(r.startDate());
        j.setEndDate(r.endDate()); j.setOfferedDailyRate(r.offeredDailyRate()); j.setNotes(r.notes().strip());
    }
    private void noPlacements(Requisition j) {
        if(placements.existsByRequisition_Id(j.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Job has placement history");
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public JobResponse create(String username, JobRequest r) {
        Requisition j=new Requisition(); j.setOrganization(company(username)); j.setStatus("OPEN");
        apply(j,r); return JobResponse.from(jobs.saveAndFlush(j));
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public JobResponse update(String username, Long id, JobRequest r) {
        Requisition j=owned(username,id); noPlacements(j);
        if(applications.existsByRequisition_Id(id)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Job has application history");
        if(!"OPEN".equals(j.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Only open jobs can be edited");
        apply(j,r); return JobResponse.from(jobs.saveAndFlush(j));
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public JobResponse cancel(String username, Long id) {
        Requisition j=owned(username,id); noPlacements(j);
        if(!"OPEN".equals(j.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Only open jobs can be cancelled");
        for(JobApplication a:applications.findByRequisition_IdOrderByIdDesc(id)) { if("PENDING".equals(a.getStatus())) a.decide("REJECTED"); else if("INVITED".equals(a.getStatus())) a.decide("CANCELLED"); }
        j.setStatus("CANCELLED"); return JobResponse.from(jobs.saveAndFlush(j));
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public void delete(String username, Long id) {
        Requisition j=owned(username,id); noPlacements(j); if(applications.existsByRequisition_Id(id)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Job has application history"); jobs.delete(j); jobs.flush();
    }
}
