package com.erp.inventory.infrastructure;

import com.erp.inventory.domain.IssueNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface IssueNoteRepository extends JpaRepository<IssueNote, UUID>,
        JpaSpecificationExecutor<IssueNote> {

    Optional<IssueNote> findByCompanyIdAndId(UUID companyId, UUID id);
}
