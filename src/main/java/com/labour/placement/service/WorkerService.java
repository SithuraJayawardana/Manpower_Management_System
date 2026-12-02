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
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly=true)
public class WorkerService {
    private final LabourerRepository workers;
    private final SkillRepository skills;
    private final PlacementRepository placements;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JobApplicationRepository applications;
    public WorkerService(LabourerRepository workers, SkillRepository skills, PlacementRepository placements,
                         UserRepository users, PasswordEncoder encoder, JobApplicationRepository applications) {
        this.workers=workers; this.skills=skills; this.placements=placements; this.users=users; this.encoder=encoder; this.applications=applications;
    }
    private Labourer own(String username) {
        return workers.findByUser_Username(username).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Worker profile not found"));
    }
    private Labourer locked(String username){return workers.lockByUsername(username).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Worker profile not found"));}
    public WorkerProfileResponse me(String username) { return WorkerProfileResponse.from(own(username)); }
    public List<WorkerSummary> browse(String status, Long skillId) {
        if(status != null && !Set.of("AVAILABLE","ASSIGNED","INACTIVE").contains(status))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid status");
        if(skillId != null && skillId <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid skill ID");
        return workers.search(status,skillId).stream().map(WorkerSummary::from).toList();
    }
    public WorkerSummary detail(Long id) {
        Labourer w=workers.findById(id).filter(x->x.getUser()!=null).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Worker not found"));
        return WorkerSummary.from(w);
    }
    @Transactional
    public WorkerProfileResponse update(String username, WorkerProfileRequest r) {
        Labourer w=locked(username);
        w.setFullName(r.fullName().strip()); w.getUser().setFullName(w.getFullName());
        w.setPhone(r.phone().strip()); w.setAddress(r.address());
        return WorkerProfileResponse.from(w);
    }
    @Transactional
    public WorkerProfileResponse status(String username, WorkerStatusRequest r) {
        Labourer w=locked(username);
        if("ASSIGNED".equals(w.getStatus()) || placements.existsByLabourer_IdAndStatus(w.getId(),"ACTIVE"))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Active assignment prevents availability changes");
        w.setStatus(r.status()); return WorkerProfileResponse.from(w);
    }
    public List<WorkerSkillResponse> listSkills(String username) {return WorkerSummary.from(own(username)).skills();}
    @Transactional
    public List<WorkerSkillResponse> addSkill(String username, Long id) {
        Labourer w=locked(username);
        Skill skill=skills.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Skill not found"));
        if(w.getSkills().stream().anyMatch(s->s.getId().equals(id)))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Skill already linked");
        w.addSkill(skill); return WorkerSummary.from(w).skills();
    }
    @Transactional
    public void removeSkill(String username, Long id) {
        Labourer w=locked(username);
        Skill skill=w.getSkills().stream().filter(s->s.getId().equals(id)).findFirst()
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Worker skill not found"));
        w.removeSkill(skill);
    }
    @Transactional
    public void delete(String username, String password) {
        Labourer w=locked(username); User u=w.getUser();
        if(password.getBytes(StandardCharsets.UTF_8).length>72 || !encoder.matches(password,u.getPasswordHash()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Incorrect password");
        if("ASSIGNED".equals(w.getStatus()) || placements.existsByLabourer_Id(w.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Placement history prevents deletion; use inactive status when eligible");
        if(applications.existsByLabourer_Id(w.getId())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Application history prevents deletion");
        w.getSkills().clear(); workers.delete(w); workers.flush();
        users.delete(u); users.flush();
    }
}
