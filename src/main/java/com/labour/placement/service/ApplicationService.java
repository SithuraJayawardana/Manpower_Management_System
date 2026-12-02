package com.labour.placement.service;
import com.labour.placement.dto.*;
import com.labour.placement.model.*;
import com.labour.placement.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;
@Service @Transactional(readOnly=true)
public class ApplicationService {
    private final JobApplicationRepository applications;
    private final RequisitionRepository jobs;
    private final LabourerRepository workers;
    private final ClientOrganizationRepository companies;
    private final PlacementRepository placements;
    public ApplicationService(JobApplicationRepository applications,RequisitionRepository jobs,LabourerRepository workers,ClientOrganizationRepository companies,PlacementRepository placements){this.applications=applications;this.jobs=jobs;this.workers=workers;this.companies=companies;this.placements=placements;}
    private ResponseStatusException error(HttpStatus status,String message){return new ResponseStatusException(status,message);}
    private Requisition lockJob(Long id){return jobs.lockById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Job not found"));}
    private Labourer worker(String name){return workers.findByUser_Username(name).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Worker not found"));}
    private Labourer lockWorker(Long id){return workers.lockById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Worker not found"));}
    private void owner(String name,Requisition job){var c=companies.findByUser_Username(name).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Company not found"));if(!c.getId().equals(job.getOrganization().getId()))throw error(HttpStatus.FORBIDDEN,"Not your job");}
    private void eligible(Requisition job,Labourer w){
        if(!List.of("OPEN","PARTIALLY_FILLED").contains(job.getStatus()) || job.getStartDate().isBefore(LocalDate.now(ZoneId.of("Asia/Colombo"))))throw error(HttpStatus.CONFLICT,"Job is not accepting applications");
        if(w.getUser()==null || !"AVAILABLE".equals(w.getStatus()) || placements.existsByLabourer_IdAndStatus(w.getId(),"ACTIVE"))throw error(HttpStatus.CONFLICT,"Worker is not available");
        if(w.getSkills().stream().noneMatch(s->s.getId().equals(job.getSkill().getId())))throw error(HttpStatus.CONFLICT,"Required skill missing");
        if(placements.countByRequisition_IdAndStatus(job.getId(),"ACTIVE")>=job.getRequiredCount())throw error(HttpStatus.CONFLICT,"Job is full");
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public ApplicationResponse apply(String name,Long id,ApplicationRequest r){
        Requisition j=lockJob(id); Labourer w=workers.lockByUsername(name).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Worker not found"));
        eligible(j,w);
        if(applications.existsByRequisition_IdAndLabourer_Id(id,w.getId()))throw error(HttpStatus.CONFLICT,"Already applied for this job");
        return ApplicationResponse.from(applications.saveAndFlush(new JobApplication(j,w,r.message())));
    }
    public List<ApplicationResponse> mine(String name){return applications.findByLabourer_IdOrderByIdDesc(worker(name).getId()).stream().map(ApplicationResponse::from).toList();}
    public List<ApplicationResponse> applicants(String name,Long id){Requisition j=jobs.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Job not found"));owner(name,j);return applications.findByRequisition_IdOrderByIdDesc(id).stream().map(ApplicationResponse::from).toList();}
    private JobApplication lockedApplication(Long id){Long jobId=applications.jobId(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Application not found"));lockJob(jobId);return applications.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Application not found"));}
    private void pending(JobApplication a){if(!"PENDING".equals(a.getStatus()))throw error(HttpStatus.CONFLICT,"Application is no longer pending");}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public ApplicationResponse withdraw(String name,Long id){JobApplication a=lockedApplication(id);if(!a.getLabourer().getId().equals(worker(name).getId()))throw error(HttpStatus.FORBIDDEN,"Not your application");pending(a);a.decide("WITHDRAWN");return ApplicationResponse.from(a);}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public ApplicationResponse reject(String name,Long id){JobApplication a=lockedApplication(id);owner(name,a.getRequisition());pending(a);a.decide("REJECTED");return ApplicationResponse.from(a);}
    public List<WorkerSummary> candidates(String name,Long id){
        Requisition j=jobs.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Job not found")); owner(name,j);
        if(!List.of("OPEN","PARTIALLY_FILLED").contains(j.getStatus()) || j.getStartDate().isBefore(LocalDate.now(ZoneId.of("Asia/Colombo"))) || placements.countByRequisition_IdAndStatus(id,"ACTIVE")>=j.getRequiredCount()) return List.of();
        return workers.search("AVAILABLE",j.getSkill().getId()).stream()
            .filter(w->!placements.existsByLabourer_IdAndStatus(w.getId(),"ACTIVE"))
            .filter(w->!applications.existsByRequisition_IdAndLabourer_Id(id,w.getId()))
            .map(WorkerSummary::from).toList();
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ApplicationResponse invite(String name,Long id,InvitationRequest request){
        Requisition j=lockJob(id); owner(name,j); Labourer w=lockWorker(request.workerId()); eligible(j,w);
        if(applications.existsByRequisition_IdAndLabourer_Id(id,w.getId()))throw error(HttpStatus.CONFLICT,"Recruitment history already exists for this worker and job");
        return ApplicationResponse.from(applications.saveAndFlush(JobApplication.invitation(j,w,request.message())));
    }
    private void invited(JobApplication a){if(!"INVITED".equals(a.getStatus()) || !"COMPANY".equals(a.getSource()))throw error(HttpStatus.CONFLICT,"Invitation is no longer pending");}
    private void invitationOwner(String name,JobApplication a){if(!a.getLabourer().getId().equals(worker(name).getId()))throw error(HttpStatus.FORBIDDEN,"Not your invitation");}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ApplicationResponse confirmInvitation(String name,Long id){
        JobApplication a=lockedApplication(id); invitationOwner(name,a); invited(a); return recruit(a);
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ApplicationResponse declineInvitation(String name,Long id){
        JobApplication a=lockedApplication(id); invitationOwner(name,a); invited(a); a.decide("DECLINED"); return ApplicationResponse.from(a);
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ApplicationResponse cancelInvitation(String name,Long id){
        JobApplication a=lockedApplication(id); owner(name,a.getRequisition()); invited(a); a.decide("CANCELLED"); return ApplicationResponse.from(a);
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED) public ApplicationResponse accept(String name,Long id){
        JobApplication a=lockedApplication(id); Requisition j=a.getRequisition();owner(name,j);pending(a); return recruit(a);
    }
    private ApplicationResponse recruit(JobApplication a){
        Requisition j=a.getRequisition();
        Labourer w=lockWorker(a.getLabourer().getId());eligible(j,w);
        if(j.getOfferedDailyRate()==null || j.getOfferedDailyRate().signum()<=0)throw error(HttpStatus.CONFLICT,"Job wage missing");
        placements.saveAndFlush(new Placement(j,w,j.getStartDate(),j.getEndDate(),j.getOfferedDailyRate(),"ACTIVE"));
        w.setStatus("ASSIGNED"); a.decide("ACCEPTED");
        long count=placements.countByRequisition_IdAndStatus(j.getId(),"ACTIVE");
        j.setStatus(count>=j.getRequiredCount()?"FULFILLED":"PARTIALLY_FILLED");
        if("FULFILLED".equals(j.getStatus()))for(JobApplication other:applications.findByRequisition_IdOrderByIdDesc(j.getId())){if("PENDING".equals(other.getStatus()))other.decide("REJECTED"); else if("INVITED".equals(other.getStatus()))other.decide("CANCELLED");}
        return ApplicationResponse.from(a);
    }
}
