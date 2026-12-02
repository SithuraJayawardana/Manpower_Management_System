package com.labour.placement.controller;
import com.labour.placement.dto.*;
import com.labour.placement.config.AccountSessionFilter;
import com.labour.placement.service.AuthService;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;

@RestController
public class AuthController {
    private final AuthService service;
    private final AuthenticationManager manager;
    private final SecurityContextRepository contexts;
    private final SessionAuthenticationStrategy sessions;
    public AuthController(AuthService service,AuthenticationManager manager,SecurityContextRepository contexts,SessionAuthenticationStrategy sessions){
        this.service=service;this.manager=manager;this.contexts=contexts;this.sessions=sessions;
    }
    @GetMapping("/api/auth/csrf") public CsrfToken csrf(CsrfToken token){return token;}
    @PostMapping("/api/auth/register/worker") @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse worker(@Valid @RequestBody WorkerRegistration r){return service.registerWorker(r);}
    @PostMapping("/api/auth/register/company") @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse company(@Valid @RequestBody CompanyRegistration r){return service.registerCompany(r);}
    @PostMapping("/api/auth/login")
    public AccountResponse login(@Valid @RequestBody LoginRequest r,HttpServletRequest req,HttpServletResponse res){
        if(r.password().getBytes(StandardCharsets.UTF_8).length>72) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid credentials");
        try {
            Authentication auth=manager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(r.username(),r.password()));
            AccountResponse account=service.account(auth.getName());
            sessions.onAuthentication(auth,req,res);
            req.getSession(true).setAttribute(AccountSessionFilter.ACCOUNT_ID,account.id());
            var context=SecurityContextHolder.createEmptyContext();context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);contexts.saveContext(context,req,res);
            return account;
        } catch(org.springframework.security.core.AuthenticationException ex){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid credentials");
        }
    }
    @GetMapping("/api/users/me") public AccountResponse me(Authentication auth){return service.account(auth.getName());}
}
