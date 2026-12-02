package com.labour.placement.controller;
import com.labour.placement.dto.*;
import com.labour.placement.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/jobs")
public class JobController {
    private final JobService service;
    public JobController(JobService service) { this.service=service; }
    @GetMapping public List<JobResponse> browse(@RequestParam(required=false) Long skillId) { return service.browse(skillId); }
    @GetMapping("/mine") public List<JobResponse> mine(Authentication a) { return service.mine(a.getName()); }
    @GetMapping("/{id}") public JobResponse detail(Authentication a,@PathVariable Long id) {
        boolean company=a.getAuthorities().stream().anyMatch(g->g.getAuthority().equals("ROLE_COMPANY"));
        boolean admin=a.getAuthorities().stream().anyMatch(g->g.getAuthority().equals("ROLE_ADMIN"));
        return service.detail(a.getName(),company,admin,id);
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public JobResponse create(Authentication a,@Valid @RequestBody JobRequest r) { return service.create(a.getName(),r); }
    @PutMapping("/{id}") public JobResponse update(Authentication a,@PathVariable Long id,@Valid @RequestBody JobRequest r) { return service.update(a.getName(),id,r); }
    @PatchMapping("/{id}/cancel") public JobResponse cancel(Authentication a,@PathVariable Long id) { return service.cancel(a.getName(),id); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication a,@PathVariable Long id) { service.delete(a.getName(),id); }
}
