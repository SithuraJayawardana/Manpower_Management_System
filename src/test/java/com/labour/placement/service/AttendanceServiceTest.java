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

class AttendanceServiceTest {
    private AttendanceLogRepository logs;
    private PlacementRepository placements;
    private RequisitionRepository jobs;
    private AttendanceService service;
    private Placement contract;
    private LocalDate today;
    @BeforeEach void setup() {
        logs=mock(AttendanceLogRepository.class);
        placements=mock(PlacementRepository.class);
        jobs=mock(RequisitionRepository.class);
        service=new AttendanceService(logs,placements,jobs);
        today=LocalDate.now(ZoneId.of("Asia/Colombo"));
        var company=new ClientOrganization(); var companyUser=new User();
        companyUser.setUsername("company"); company.setUser(companyUser);
        var worker=new Labourer(); var workerUser=new User();
        workerUser.setUsername("worker"); worker.setUser(workerUser);
        var job=new Requisition(company,new Skill(),2,today.minusDays(5),today.plusDays(5),"OPEN","Test"); job.setId(30L);
        contract=new Placement(job,worker,job.getStartDate(),job.getEndDate(),new BigDecimal("4500.00"),"ACTIVE"); contract.setId(1L);
        when(placements.findById(1L)).thenReturn(Optional.of(contract));
        when(placements.jobId(1L)).thenReturn(Optional.of(30L));
        when(jobs.lockById(30L)).thenReturn(Optional.of(job));
        when(logs.saveAndFlush(any(AttendanceLog.class))).thenAnswer(i->i.getArgument(0));
    }
    private AttendanceRequest request(LocalDate d,String status,String hours) {
        return new AttendanceRequest(d,status,new BigDecimal(hours),"Test");
    }
    private AttendanceLog row(LocalDate d,String status,String hours) {
        return new AttendanceLog(contract,d,status,new BigDecimal(hours),"Test");
    }
    private void fails(HttpStatus status,org.junit.jupiter.api.function.Executable action) {
        assertEquals(status,assertThrows(ResponseStatusException.class,action).getStatusCode());
        verify(logs,never()).saveAndFlush(any(AttendanceLog.class));
    }
    @Test void fullDayEarns4500() { assertEquals(new BigDecimal("4500.00"),service.create("company",1L,request(today,"PRESENT","8")).earnedWage()); }
    @Test void halfDayEarns2250() { assertEquals(new BigDecimal("2250.00"),service.create("company",1L,request(today,"HALF_DAY","4")).earnedWage()); }
    @Test void absentEarnsZero() { assertEquals(new BigDecimal("0.00"),service.create("company",1L,request(today,"ABSENT","0")).earnedWage()); }
    @Test void mixedAttendanceSummary() {
        when(logs.findByPlacement_IdOrderByWorkDateAsc(1L)).thenReturn(List.of(row(today.minusDays(2),"PRESENT","8"),row(today.minusDays(1),"HALF_DAY","4"),row(today,"ABSENT","0")));
        var result=service.summary("worker","WORKER",1L);
        assertEquals(3L,result.recordedDays()); assertEquals(1L,result.presentDays()); assertEquals(1L,result.halfDays()); assertEquals(1L,result.absentDays());
        assertEquals(0,new BigDecimal("12").compareTo(result.totalHours())); assertEquals(new BigDecimal("6750.00"),result.earnedWages());
    }
    @Test void noAttendanceEarnsZero() { assertEquals(new BigDecimal("0.00"),service.summary("worker","WORKER",1L).earnedWages()); }
    @Test void futureDateBlocked() { fails(HttpStatus.BAD_REQUEST,()->service.create("company",1L,request(today.plusDays(1),"PRESENT","8"))); }
    @Test void beforeContractBlocked() { fails(HttpStatus.BAD_REQUEST,()->service.create("company",1L,request(today.minusDays(6),"PRESENT","8"))); }
    @Test void duplicateDateBlocked() { when(logs.findByPlacement_IdAndWorkDate(1L,today)).thenReturn(Optional.of(row(today,"PRESENT","8"))); fails(HttpStatus.CONFLICT,()->service.create("company",1L,request(today,"PRESENT","8"))); }
    @Test void foreignCompanyBlocked() { fails(HttpStatus.FORBIDDEN,()->service.create("other",1L,request(today,"PRESENT","8"))); }
    @Test void foreignWorkerCannotRead() { fails(HttpStatus.FORBIDDEN,()->service.summary("other","WORKER",1L)); }
    @Test void absentWithHoursBlocked() { fails(HttpStatus.BAD_REQUEST,()->service.create("company",1L,request(today,"ABSENT","8"))); }
    @Test void completedContractBlocked() { contract.setStatus("COMPLETED"); fails(HttpStatus.CONFLICT,()->service.create("company",1L,request(today,"PRESENT","8"))); }
    @Test void updateChangesEarnedWage() { when(logs.findByPlacement_IdAndWorkDate(1L,today)).thenReturn(Optional.of(row(today,"PRESENT","8"))); assertEquals(new BigDecimal("2250.00"),service.update("company",1L,today,request(today,"HALF_DAY","4")).earnedWage()); }
}
