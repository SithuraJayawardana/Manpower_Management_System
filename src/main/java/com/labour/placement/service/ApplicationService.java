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
        if(!"AVAILABLE".equals(w.getStatus()) || placements.existsByLabourer_IdAndStatus(w.getId(),"ACTIVE"))throw error(HttpStatus.CONFLICT,"Worker is not available");
        if(w.getSkills().stream().noneMatch(s->s.getId().equals(job.getSkill().getId())))throw error(HttpStatus.CONFLICT,"Required skill missing");
        if(placements.countByRequisition_IdAndStatus(job.getId(),"ACTIVE")>=job.getRequiredCount())throw error(HttpStatus.CONFLICT,"Job is full");
    }
    @Transactional public ApplicationResponse apply(String name,Long id,ApplicationRequest r){
        Requisition j=lockJob(id); Labourer w=workers.lockByUsername(name).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Worker not found"));
        eligible(j,w);
        if(applications.existsByRequisition_IdAndLabourer_Id(id,w.getId()))throw error(HttpStatus.CONFLICT,"Already applied for this job");
        return ApplicationResponse.from(applications.saveAndFlush(new JobApplication(j,w,r.message())));
    }
    public List<ApplicationResponse> mine(String name){return applications.findByLabourer_IdOrderByIdDesc(worker(name).getId()).stream().map(ApplicationResponse::from).toList();}
    public List<ApplicationResponse> applicants(String name,Long id){Requisition j=jobs.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Job not found"));owner(name,j);return applications.findByRequisition_IdOrderByIdDesc(id).stream().map(ApplicationResponse::from).toList();}
    private JobApplication lockedApplication(Long id){Long jobId=applications.jobId(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Application not found"));lockJob(jobId);return applications.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Application not found"));}
    private void pending(JobApplication a){if(!"PENDING".equals(a.getStatus()))throw error(HttpStatus.CONFLICT,"Application is no longer pending");}
    @Transactional public ApplicationResponse withdraw(String name,Long id){JobApplication a=lockedApplication(id);if(!a.getLabourer().getId().equals(worker(name).getId()))throw error(HttpStatus.FORBIDDEN,"Not your application");pending(a);a.decide("WITHDRAWN");return ApplicationResponse.from(a);}
    @Transactional public ApplicationResponse reject(String name,Long id){JobApplication a=lockedApplication(id);owner(name,a.getRequisition());pending(a);a.decide("REJECTED");return ApplicationResponse.from(a);}
    @Transactional public ApplicationResponse accept(String name,Long id){
        JobApplication a=lockedApplication(id); Requisition j=a.getRequisition();owner(name,j);pending(a);
        Labourer w=lockWorker(a.getLabourer().getId());eligible(j,w);
        if(j.getOfferedDailyRate()==null || j.getOfferedDailyRate().signum()<=0)throw error(HttpStatus.CONFLICT,"Job wage missing");
        placements.saveAndFlush(new Placement(j,w,j.getStartDate(),j.getEndDate(),j.getOfferedDailyRate(),"ACTIVE"));
        w.setStatus("ASSIGNED"); a.decide("ACCEPTED");
        long count=placements.countByRequisition_IdAndStatus(j.getId(),"ACTIVE");
        j.setStatus(count>=j.getRequiredCount()?"FULFILLED":"PARTIALLY_FILLED");
        if("FULFILLED".equals(j.getStatus()))for(JobApplication other:applications.findByRequisition_IdOrderByIdDesc(j.getId()))if("PENDING".equals(other.getStatus()))other.decide("REJECTED");
        return ApplicationResponse.from(a);
    }
}
