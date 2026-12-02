package com.labour.placement.service;
import com.labour.placement.dto.*;
import com.labour.placement.model.*;
import com.labour.placement.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly=true)
public class AttendanceService {
    private final AttendanceLogRepository logs;
    private final PlacementRepository placements;
    private final RequisitionRepository jobs;
    public AttendanceService(AttendanceLogRepository logs, PlacementRepository placements, RequisitionRepository jobs) {
        this.logs=logs; this.placements=placements; this.jobs=jobs;
    }
    private ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status,message);
    }
    private Placement find(Long id) {
        return placements.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Contract not found"));
    }
    private void authorize(Placement p, String username, String role) {
        boolean allowed=switch(role) {
            case "COMPANY" -> p.getRequisition().getOrganization().getUser()!=null && username.equals(p.getRequisition().getOrganization().getUser().getUsername());
            case "WORKER" -> p.getLabourer().getUser()!=null && username.equals(p.getLabourer().getUser().getUsername());
            case "ADMIN" -> true;
            default -> false;
        };
        if(!allowed) throw error(HttpStatus.FORBIDDEN,"Not your contract");
    }
    public List<AttendanceResponse> list(String username,String role,Long id) {
        authorize(find(id),username,role);
        return logs.findByPlacement_IdOrderByWorkDateAsc(id).stream().map(AttendanceResponse::from).toList();
    }
    public AttendanceSummary summary(String username,String role,Long id) {
        Placement p=find(id); authorize(p,username,role);
        var rows=logs.findByPlacement_IdOrderByWorkDateAsc(id);
        long present=rows.stream().filter(a->"PRESENT".equals(a.getStatus())).count();
        long half=rows.stream().filter(a->"HALF_DAY".equals(a.getStatus())).count();
        long absent=rows.stream().filter(a->"ABSENT".equals(a.getStatus())).count();
        BigDecimal hours=rows.stream().map(AttendanceLog::getHoursWorked).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal wages=rows.stream().map(AttendanceResponse::from).map(AttendanceResponse::earnedWage).reduce(new BigDecimal("0.00"),BigDecimal::add);
        return new AttendanceSummary(id,rows.size(),present,half,absent,hours,p.getAgreedDailyWage(),wages);
    }
    private Placement writable(String username,Long id,AttendanceRequest r) {
        Long jobId=placements.jobId(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Contract not found"));
        // Same job lock as contract completion and recruitment.
        jobs.lockById(jobId).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Job not found"));
        Placement p=find(id); authorize(p,username,"COMPANY");
        if(!"ACTIVE".equals(p.getStatus())) throw error(HttpStatus.CONFLICT,"Contract is not active");
        if(r.workDate().isBefore(p.getStartDate()) || r.workDate().isAfter(p.getEndDate()) || r.workDate().isAfter(LocalDate.now(ZoneId.of("Asia/Colombo"))))
            throw error(HttpStatus.BAD_REQUEST,"Work date must be within contract dates and not in the future");
        if(("ABSENT".equals(r.status()) && r.hoursWorked().signum()!=0) || (!"ABSENT".equals(r.status()) && r.hoursWorked().signum()<=0))
            throw error(HttpStatus.BAD_REQUEST,"Hours must be zero for absence and positive for worked days");
        return p;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public AttendanceResponse create(String username,Long id,AttendanceRequest r) {
        Placement p=writable(username,id,r);
        if(logs.findByPlacement_IdAndWorkDate(id,r.workDate()).isPresent()) throw error(HttpStatus.CONFLICT,"Attendance already recorded for this date");
        return AttendanceResponse.from(logs.saveAndFlush(new AttendanceLog(p,r.workDate(),r.status(),r.hoursWorked(),r.remarks())));
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public AttendanceResponse update(String username,Long id,LocalDate date,AttendanceRequest r) {
        if(!date.equals(r.workDate())) throw error(HttpStatus.BAD_REQUEST,"Work date cannot be changed");
        writable(username,id,r);
        AttendanceLog a=logs.findByPlacement_IdAndWorkDate(id,date).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Attendance not found"));
        a.setStatus(r.status()); a.setHoursWorked(r.hoursWorked()); a.setRemarks(r.remarks());
        return AttendanceResponse.from(logs.saveAndFlush(a));
    }
}
