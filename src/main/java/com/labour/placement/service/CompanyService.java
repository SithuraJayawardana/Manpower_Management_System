package com.labour.placement.service;

import com.labour.placement.dto.*;
import com.labour.placement.model.*;
import com.labour.placement.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@Transactional(readOnly=true)
public class CompanyService {
    private final ClientOrganizationRepository companies;
    private final RequisitionRepository requisitions;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public CompanyService(ClientOrganizationRepository companies, RequisitionRepository requisitions,
                          UserRepository users, PasswordEncoder encoder) {
        this.companies=companies; this.requisitions=requisitions; this.users=users; this.encoder=encoder;
    }

    private ClientOrganization own(String username) {
        return companies.findByUser_Username(username).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Company profile not found"));
    }

    public CompanyProfileResponse me(String username) {
        return CompanyProfileResponse.from(own(username));
    }

    @Transactional
    public CompanyProfileResponse update(String username, CompanyProfileRequest r) {
        ClientOrganization c=own(username);
        String email=r.email().strip().toLowerCase(Locale.ROOT);
        if(companies.existsByEmailAndIdNot(email,c.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already in use");
        c.setOrgName(r.orgName().strip());
        c.setContactPerson(r.contactPerson().strip());
        c.setEmail(email);
        c.setPhone(r.phone().strip());
        c.setAddress(r.address());
        c.getUser().setFullName(c.getContactPerson());
        companies.flush();
        return CompanyProfileResponse.from(c);
    }

    @Transactional
    public void delete(String username, String password) {
        ClientOrganization c=own(username);
        User u=c.getUser();
        if(password.getBytes(StandardCharsets.UTF_8).length>72 || !encoder.matches(password,u.getPasswordHash()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Incorrect password");
        if(requisitions.existsByOrganization_Id(c.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Job history prevents account deletion");
        companies.delete(c);
        companies.flush();
        users.delete(u);
        users.flush();
    }
}
