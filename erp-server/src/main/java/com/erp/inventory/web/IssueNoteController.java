package com.erp.inventory.web;

import com.erp.inventory.application.IssueNoteService;
import com.erp.inventory.web.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/inventory/issue-notes")
@RequiredArgsConstructor
public class IssueNoteController {

    private final IssueNoteService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssueNoteDetailDto create(@RequestBody @Valid CreateIssueNoteRequest request) {
        return service.createIssueNote(request);
    }

    @GetMapping
    public Page<IssueNoteSummaryDto> list(
            @RequestParam(required = false) UUID storeId,
            Pageable pageable) {
        return service.listIssueNotes(storeId, pageable);
    }

    @GetMapping("/{id}")
    public IssueNoteDetailDto getById(@PathVariable UUID id) {
        return service.getIssueNote(id);
    }

    @PostMapping("/{id}/confirm")
    public IssueNoteDetailDto confirm(@PathVariable UUID id) {
        return service.confirmIssue(id);
    }

    @PostMapping("/{id}/void")
    public IssueNoteDetailDto voidNote(
            @PathVariable UUID id,
            @RequestBody @Valid VoidIssueNoteRequest request) {
        return service.voidIssueNote(id, request.reason());
    }
}
