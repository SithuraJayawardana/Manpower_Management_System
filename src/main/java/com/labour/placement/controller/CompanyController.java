package com.labour.placement.controller;

import com.labour.placement.dto.*;
import com.labour.placement.service.CompanyService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/companies/me")
public class CompanyController {
    private final CompanyService service;
    public CompanyController(CompanyService service) {this.service=service;}

    @GetMapping
    public CompanyProfileResponse me(Authentication a) {return service.me(a.getName());}

    @PutMapping
    public CompanyProfileResponse update(Authentication a, @Valid @RequestBody CompanyProfileRequest r) {
        return service.update(a.getName(),r);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication a, @Valid @RequestBody CompanyDeleteRequest r,
                       HttpServletRequest req, HttpServletResponse res) {
        service.delete(a.getName(),r.password());
        new SecurityContextLogoutHandler().logout(req,res,a);
    }
}
