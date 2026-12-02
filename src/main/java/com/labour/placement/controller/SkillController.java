package com.labour.placement.controller;

import com.labour.placement.dto.SkillRequest;
import com.labour.placement.model.Skill;
import com.labour.placement.service.SkillService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/skills")
public class SkillController {
    private final SkillService service;
    public SkillController(SkillService service) { this.service = service; }
    @GetMapping
    public List<Skill> findAll() { return service.findAll(); }
    @GetMapping("/{id}")
    public Skill findById(@PathVariable Long id) { return service.findById(id); }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Skill create(@Valid @RequestBody SkillRequest request) { return service.create(request); }
    @PutMapping("/{id}")
    public Skill update(@PathVariable Long id, @Valid @RequestBody SkillRequest request) { return service.update(id, request); }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
