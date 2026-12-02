package com.labour.placement.controller;
import com.labour.placement.dto.*;
import com.labour.placement.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
@RestController
@RequestMapping("/api/contracts/{id}/attendance")
public class AttendanceController {
    private final AttendanceService service;
    public AttendanceController(AttendanceService service){this.service=service;}
    private String role(Authentication auth){return auth.getAuthorities().stream().map(a->a.getAuthority()).filter(a->a.startsWith("ROLE_")).map(a->a.substring(5)).findFirst().orElse("");}
    @GetMapping public List<AttendanceResponse> list(Authentication auth,@PathVariable Long id){return service.list(auth.getName(),role(auth),id);}
    @GetMapping("/summary") public AttendanceSummary summary(Authentication auth,@PathVariable Long id){return service.summary(auth.getName(),role(auth),id);}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public AttendanceResponse create(Authentication auth,@PathVariable Long id,@Valid @RequestBody AttendanceRequest request){return service.create(auth.getName(),id,request);}
    @PutMapping("/{date}") public AttendanceResponse update(Authentication auth,@PathVariable Long id,@PathVariable @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,@Valid @RequestBody AttendanceRequest request){return service.update(auth.getName(),id,date,request);}
}
