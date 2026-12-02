package com.labour.placement.service;

import com.labour.placement.dto.*;
import com.labour.placement.model.*;
import com.labour.placement.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class ApplicationServiceTest {
    private JobApplicationRepository applications;
    private RequisitionRepository jobs;
    private LabourerRepository workers;
    private ClientOrganizationRepository companies;
    private PlacementRepository placements;
    private ApplicationService service;
    private Requisition job;
    private Labourer worker;
    private ClientOrganization company;
    private Skill skill;
    private JobApplication invitation;

    @BeforeEach void setup() {
        applications = mock(JobApplicationRepository.class);
        jobs = mock(RequisitionRepository.class);
        workers = mock(LabourerRepository.class);
        companies = mock(ClientOrganizationRepository.class);
        placements = mock(PlacementRepository.class);
        service = new ApplicationService(applications,jobs,workers,companies,placements);
        company = new ClientOrganization(); company.setId(10L); company.setOrgName("Test Company");
        skill = new Skill(); skill.setId(2L); skill.setSkillName("Electrician");
        worker = new Labourer(); worker.setId(20L); worker.setFullName("Test Worker");
        worker.setUser(new User()); worker.setStatus("AVAILABLE"); worker.setSkills(new HashSet<>(Set.of(skill)));
        LocalDate start = LocalDate.now(ZoneId.of("Asia/Colombo")).plusDays(10);
        job = new Requisition(company,skill,2,start,start.plusDays(5),"OPEN","Test job");
        job.setId(30L); job.setOfferedDailyRate(new BigDecimal("5000.00"));
        invitation = JobApplication.invitation(job,worker,"Test invitation");
        when(jobs.lockById(30L)).thenReturn(Optional.of(job));
        when(jobs.findById(30L)).thenReturn(Optional.of(job));
        when(workers.lockById(20L)).thenReturn(Optional.of(worker));
        when(workers.findByUser_Username("worker")).thenReturn(Optional.of(worker));
        when(workers.lockByUsername("worker")).thenReturn(Optional.of(worker));
        when(companies.findByUser_Username("company")).thenReturn(Optional.of(company));
        when(applications.jobId(40L)).thenReturn(Optional.of(30L));
        when(applications.findById(40L)).thenReturn(Optional.of(invitation));
        when(applications.saveAndFlush(any(JobApplication.class))).thenAnswer(i -> i.getArgument(0));
    }
    private void fails(HttpStatus status, org.junit.jupiter.api.function.Executable action) {
        assertEquals(status, assertThrows(ResponseStatusException.class,action).getStatusCode());
        verify(placements,never()).saveAndFlush(any(Placement.class));
    }
    private void noRecruitment() {
        verify(placements,never()).saveAndFlush(any(Placement.class));
        assertEquals("AVAILABLE",worker.getStatus());
        assertEquals("OPEN",job.getStatus());
    }
    private void foreignCompany() {
        ClientOrganization other = new ClientOrganization(); other.setId(99L);
        when(companies.findByUser_Username("other")).thenReturn(Optional.of(other));
    }
    private void foreignWorker() {
        Labourer other = new Labourer(); other.setId(99L);
        when(workers.findByUser_Username("other")).thenReturn(Optional.of(other));
    }
    @Test void candidatesIncludeEligibleWorker() {
        when(workers.search("AVAILABLE",2L)).thenReturn(List.of(worker));
        assertEquals(List.of(20L),service.candidates("company",30L).stream().map(WorkerSummary::id).toList());
    }
    @Test void candidatesExcludeRecruitmentHistory() {
        when(workers.search("AVAILABLE",2L)).thenReturn(List.of(worker));
        when(applications.existsByRequisition_IdAndLabourer_Id(30L,20L)).thenReturn(true);
        assertTrue(service.candidates("company",30L).isEmpty());
    }
    @Test void candidatesExcludeActivePlacement() {
        when(workers.search("AVAILABLE",2L)).thenReturn(List.of(worker));
        when(placements.existsByLabourer_IdAndStatus(20L,"ACTIVE")).thenReturn(true);
        assertTrue(service.candidates("company",30L).isEmpty());
    }
    @Test void candidatesEmptyWhenFull() {
        when(placements.countFulfilledVacancies(30L)).thenReturn(2L);
        assertTrue(service.candidates("company",30L).isEmpty());
    }
    @Test void candidateListRestrictedToOwner() {
        foreignCompany(); fails(HttpStatus.FORBIDDEN,()->service.candidates("other",30L));
    }
    @Test void invitationCreatedWithoutPlacement() {
        var result=service.invite("company",30L,new InvitationRequest(20L,"Offer"));
        assertEquals("INVITED",result.status()); assertEquals("COMPANY",result.source());
        assertEquals(20L,result.workerId()); assertEquals("Offer",result.message());
        verify(applications).saveAndFlush(any(JobApplication.class)); noRecruitment();
    }
    @Test void duplicateInvitationBlocked() {
        when(applications.existsByRequisition_IdAndLabourer_Id(30L,20L)).thenReturn(true);
        fails(HttpStatus.CONFLICT,()->service.invite("company",30L,new InvitationRequest(20L,"Offer")));
        verify(applications,never()).saveAndFlush(any(JobApplication.class));
    }
    @Test void unavailableWorkerBlocked() {
        worker.setStatus("ASSIGNED");
        fails(HttpStatus.CONFLICT,()->service.invite("company",30L,new InvitationRequest(20L,"Offer")));
    }
    @Test void missingSkillBlocked() {
        worker.getSkills().clear();
        fails(HttpStatus.CONFLICT,()->service.invite("company",30L,new InvitationRequest(20L,"Offer")));
    }
    @Test void foreignCompanyCannotInvite() {
        foreignCompany(); fails(HttpStatus.FORBIDDEN,()->service.invite("other",30L,new InvitationRequest(20L,"Offer")));
    }
    @Test void fullJobCannotInvite() {
        when(placements.countFulfilledVacancies(30L)).thenReturn(2L);
        fails(HttpStatus.CONFLICT,()->service.invite("company",30L,new InvitationRequest(20L,"Offer")));
    }
    @Test void workerCanViewInvitation() {
        when(applications.findByLabourer_IdOrderByIdDesc(20L)).thenReturn(List.of(invitation));
        assertEquals("INVITED",service.mine("worker").get(0).status());
    }
    @Test void acceptanceCreatesPlacementAndUpdatesStatuses() {
        when(placements.countFulfilledVacancies(30L)).thenReturn(0L,1L);
        var result=service.confirmInvitation("worker",40L);
        assertEquals("ACCEPTED",result.status()); assertEquals("ASSIGNED",worker.getStatus());
        assertEquals("PARTIALLY_FILLED",job.getStatus());
        var capture=org.mockito.ArgumentCaptor.forClass(Placement.class);
        verify(placements).saveAndFlush(capture.capture());
        Placement p=capture.getValue(); assertSame(job,p.getRequisition()); assertSame(worker,p.getLabourer());
        assertEquals(job.getOfferedDailyRate(),p.getAgreedDailyWage());
        assertEquals(job.getStartDate(),p.getStartDate()); assertEquals(job.getEndDate(),p.getEndDate()); assertEquals("ACTIVE",p.getStatus());
    }
    @Test void lastVacancyClosesOtherRecruitmentRequests() {
        job.setRequiredCount(1);
        Labourer otherWorker=new Labourer(); otherWorker.setId(21L);
        Labourer thirdWorker=new Labourer(); thirdWorker.setId(22L);
        var otherInvitation=JobApplication.invitation(job,otherWorker,"Other");
        var otherApplication=new JobApplication(job,thirdWorker,"Other");
        when(placements.countFulfilledVacancies(30L)).thenReturn(0L,1L);
        when(applications.findByRequisition_IdOrderByIdDesc(30L)).thenReturn(List.of(invitation,otherInvitation,otherApplication));
        service.confirmInvitation("worker",40L);
        assertEquals("FULFILLED",job.getStatus()); assertEquals("ACCEPTED",invitation.getStatus());
        assertEquals("CANCELLED",otherInvitation.getStatus()); assertEquals("REJECTED",otherApplication.getStatus());
    }
    @Test void capacityRecheckedAtAcceptance() {
        when(placements.countFulfilledVacancies(30L)).thenReturn(2L);
        fails(HttpStatus.CONFLICT,()->service.confirmInvitation("worker",40L));
        assertEquals("INVITED",invitation.getStatus());
    }
    @Test void availabilityRecheckedAtAcceptance() {
        worker.setStatus("ASSIGNED"); fails(HttpStatus.CONFLICT,()->service.confirmInvitation("worker",40L));
    }
    @Test void anotherWorkerCannotAccept() {
        foreignWorker(); fails(HttpStatus.FORBIDDEN,()->service.confirmInvitation("other",40L));
    }
    @Test void workerCanDecline() {
        assertEquals("DECLINED",service.declineInvitation("worker",40L).status()); noRecruitment();
    }
    @Test void anotherWorkerCannotDecline() {
        foreignWorker(); fails(HttpStatus.FORBIDDEN,()->service.declineInvitation("other",40L));
    }
    @Test void companyCanCancel() {
        assertEquals("CANCELLED",service.cancelInvitation("company",40L).status()); noRecruitment();
    }
    @Test void foreignCompanyCannotCancel() {
        foreignCompany(); fails(HttpStatus.FORBIDDEN,()->service.cancelInvitation("other",40L));
    }
    @Test void closedInvitationCannotBeAccepted() {
        invitation.decide("DECLINED"); fails(HttpStatus.CONFLICT,()->service.confirmInvitation("worker",40L));
    }
    @Test void companyCannotAcceptOwnInvitationThroughApplicationEndpoint() {
        fails(HttpStatus.CONFLICT,()->service.accept("company",40L));
    }
    @Test void workerApplicationStillWorks() {
        var result=service.apply("worker",30L,new ApplicationRequest("Apply"));
        assertEquals("PENDING",result.status()); assertEquals("WORKER",result.source()); noRecruitment();
    }
    @Test void companyCanStillAcceptWorkerApplication() {
        var application=new JobApplication(job,worker,"Apply");
        when(applications.findById(40L)).thenReturn(Optional.of(application));
        when(placements.countFulfilledVacancies(30L)).thenReturn(0L,1L);
        assertEquals("ACCEPTED",service.accept("company",40L).status());
        assertEquals("ASSIGNED",worker.getStatus()); verify(placements).saveAndFlush(any(Placement.class));
    }
    @Test void completedAndActiveVacanciesBlockNewApplication() {
        when(placements.countFulfilledVacancies(30L)).thenReturn(2L);
        fails(HttpStatus.CONFLICT,()->service.apply("worker",30L,new ApplicationRequest("Apply")));
        verify(applications,never()).saveAndFlush(any(JobApplication.class));
    }
    @Test void existingFulfilledVacancyAndNewPlacementFillJob() {
        when(placements.countFulfilledVacancies(30L)).thenReturn(1L,2L);
        service.confirmInvitation("worker",40L);
        assertEquals("FULFILLED",job.getStatus());
        verify(placements,times(2)).countFulfilledVacancies(30L);
    }
}
