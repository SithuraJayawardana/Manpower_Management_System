package com.labour.placement.controller;
import com.labour.placement.dto.*;
import com.labour.placement.service.WorkerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/workers")
public class WorkerController {
    private final WorkerService service;
    public WorkerController(WorkerService service){this.service=service;}
    @GetMapping("/me") public WorkerProfileResponse me(Authentication a){return service.me(a.getName());}
    @PutMapping("/me") public WorkerProfileResponse update(Authentication a,@Valid @RequestBody WorkerProfileRequest r){return service.update(a.getName(),r);}
    @PatchMapping("/me/status") public WorkerProfileResponse status(Authentication a,@Valid @RequestBody WorkerStatusRequest r){return service.status(a.getName(),r);}
    @GetMapping public List<WorkerSummary> browse(@RequestParam(required=false) String status,@RequestParam(required=false) Long skillId){return service.browse(status,skillId);}
    @GetMapping("/{id}") public WorkerSummary detail(@PathVariable Long id){return service.detail(id);}
    @GetMapping("/me/skills") public List<WorkerSkillResponse> skills(Authentication a){return service.listSkills(a.getName());}
    @PostMapping("/me/skills") @ResponseStatus(HttpStatus.CREATED)
    public List<WorkerSkillResponse> add(Authentication a,@Valid @RequestBody WorkerSkillRequest r){return service.addSkill(a.getName(),r.skillId());}
    @DeleteMapping("/me/skills/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(Authentication a,@PathVariable Long id){service.removeSkill(a.getName(),id);}
    @DeleteMapping("/me") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication a,@Valid @RequestBody WorkerDeleteRequest r,HttpServletRequest req,HttpServletResponse res){
        service.delete(a.getName(),r.password()); new SecurityContextLogoutHandler().logout(req,res,a);
    }
}
