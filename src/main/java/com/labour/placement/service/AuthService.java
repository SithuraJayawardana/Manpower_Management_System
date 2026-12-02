package com.labour.placement.service;
import com.labour.placement.dto.*;
import com.labour.placement.model.*;
import com.labour.placement.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository users;
    private final LabourerRepository workers;
    private final ClientOrganizationRepository companies;
    private final PasswordEncoder encoder;
    public AuthService(UserRepository users, LabourerRepository workers, ClientOrganizationRepository companies, PasswordEncoder encoder) {
        this.users=users; this.workers=workers; this.companies=companies; this.encoder=encoder;
    }
    private User create(String username,String password,String name,String role) {
        username=username.toLowerCase(Locale.ROOT);
        if (password.getBytes(StandardCharsets.UTF_8).length>72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password exceeds 72 UTF-8 bytes");
        if(users.existsByUsername(username)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Username already exists");
        return users.save(new User(username,encoder.encode(password),name.trim(),role));
    }
    @Transactional
    public AccountResponse registerWorker(WorkerRegistration r) {
        User u=create(r.username(),r.password(),r.fullName(),"WORKER");
        Labourer w=new Labourer(r.nicOrId().trim(),r.fullName().trim(),r.phone().trim(),r.address(),"AVAILABLE");
        w.setUser(u); workers.saveAndFlush(w);
        return AccountResponse.from(u);
    }
    @Transactional
    public AccountResponse registerCompany(CompanyRegistration r) {
        User u=create(r.username(),r.password(),r.contactPerson(),"COMPANY");
        ClientOrganization c=new ClientOrganization(r.orgName().trim(),r.contactPerson().trim(),r.email().trim().toLowerCase(Locale.ROOT),r.phone().trim(),r.address());
        c.setUser(u); companies.saveAndFlush(c);
        return AccountResponse.from(u);
    }
    @Transactional(readOnly=true)
    public AccountResponse account(String username) {
        return AccountResponse.from(users.findByUsername(username).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED)));
    }
}
