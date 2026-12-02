package com.labour.placement.controller;

import com.labour.placement.dto.ContractResponse;
import com.labour.placement.service.ContractService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/contracts")
public class ContractController {
    private final ContractService service;
    public ContractController(ContractService service) { this.service = service; }

    private String role(Authentication auth) {
        return auth.getAuthorities().stream().map(a -> a.getAuthority())
            .filter(a -> a.startsWith("ROLE_")).map(a -> a.substring(5)).findFirst().orElse("");
    }

    @GetMapping("/mine")
    public List<ContractResponse> mine(Authentication auth) {
        return service.mine(auth.getName(), role(auth));
    }

    @GetMapping("/{id}")
    public ContractResponse detail(Authentication auth, @PathVariable Long id) {
        return service.detail(auth.getName(), role(auth), id);
    }

    @PatchMapping("/{id}/complete")
    public ContractResponse complete(Authentication auth, @PathVariable Long id) {
        return service.complete(auth.getName(), id);
    }

    @PatchMapping("/{id}/terminate")
    public ContractResponse terminate(Authentication auth, @PathVariable Long id) {
        return service.terminate(auth.getName(), id);
    }
}
