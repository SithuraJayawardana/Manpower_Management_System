package com.labour.placement.controller;
import com.labour.placement.dto.*;
import com.labour.placement.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;
@RestController
@RequestMapping("/api")
public class ApplicationController {
    private final ApplicationService service;
    public ApplicationController(ApplicationService service){this.service=service;}
    @PostMapping("/jobs/{id}/applications") @ResponseStatus(HttpStatus.CREATED) public ApplicationResponse apply(Principal p,@PathVariable Long id,@Valid @RequestBody ApplicationRequest r){return service.apply(p.getName(),id,r);}
    @GetMapping("/jobs/{id}/applications") public List<ApplicationResponse> applicants(Principal p,@PathVariable Long id){return service.applicants(p.getName(),id);}
    @GetMapping("/applications/mine") public List<ApplicationResponse> mine(Principal p){return service.mine(p.getName());}
    @PatchMapping("/applications/{id}/withdraw") public ApplicationResponse withdraw(Principal p,@PathVariable Long id){return service.withdraw(p.getName(),id);}
    @PatchMapping("/applications/{id}/reject") public ApplicationResponse reject(Principal p,@PathVariable Long id){return service.reject(p.getName(),id);}
    @PatchMapping("/applications/{id}/accept") public ApplicationResponse accept(Principal p,@PathVariable Long id){return service.accept(p.getName(),id);}
}
