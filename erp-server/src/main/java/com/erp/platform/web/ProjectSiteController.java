package com.erp.platform.web;

import com.erp.platform.application.ProjectSiteService;
import com.erp.platform.web.dto.ProjectSiteRequest;
import com.erp.platform.web.dto.ProjectSiteResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/platform/project-sites")
@RequiredArgsConstructor
public class ProjectSiteController {

    private final ProjectSiteService projectSiteService;

    @GetMapping
    public List<ProjectSiteResponse> list() {
        return projectSiteService.listAll();
    }

    @PostMapping
    public ResponseEntity<ProjectSiteResponse> create(@Valid @RequestBody ProjectSiteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(projectSiteService.create(request));
    }

    @GetMapping("/{id}")
    public ProjectSiteResponse get(@PathVariable UUID id) {
        return projectSiteService.get(id);
    }

    @PutMapping("/{id}")
    public ProjectSiteResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody ProjectSiteRequest request) {
        return projectSiteService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        projectSiteService.delete(id);
    }
}
