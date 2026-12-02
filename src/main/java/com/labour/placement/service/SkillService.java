package com.labour.placement.service;

import com.labour.placement.dto.SkillRequest;
import com.labour.placement.model.Skill;
import com.labour.placement.repository.SkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SkillService {
    private final SkillRepository repository;
    public SkillService(SkillRepository repository) { this.repository = repository; }
    public List<Skill> findAll() { return repository.findAll(); }
    public Skill findById(Long id) {
        return repository.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Skill not found"));
    }
    @Transactional
    public Skill create(SkillRequest request) {
        return repository.saveAndFlush(apply(new Skill(), request));
    }
    @Transactional
    public Skill update(Long id, SkillRequest request) {
        return repository.saveAndFlush(apply(findById(id), request));
    }
    @Transactional
    public void delete(Long id) {
        repository.delete(findById(id));
        repository.flush();
    }
    private Skill apply(Skill skill, SkillRequest request) {
        skill.setSkillName(request.skillName().strip());
        skill.setCategory(request.category());
        skill.setDescription(request.description());
        skill.setStandardDailyRate(request.standardDailyRate());
        return skill;
    }
}
