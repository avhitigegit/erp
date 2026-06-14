package com.erp.platform.application;

import com.erp.platform.domain.DocumentSequence;
import com.erp.platform.infrastructure.DocumentSequenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class DocumentSequenceService {

    private final DocumentSequenceRepository repo;
    private final CurrentUser currentUser;

    /**
     * Atomically claims and returns the next document number for the given doc type.
     * Format: PREFIX-YYYY-NNNN (year-reset sequences) or PREFIX-NNNN (non-reset).
     */
    @Transactional
    public String nextNumber(String docType) {
        return nextNumber(docType, currentUser.getCompanyId());
    }

    @Transactional
    public String nextNumber(String docType, java.util.UUID companyId) {
        DocumentSequence seq = repo.findByCompanyIdAndDocType(companyId, docType)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No document sequence configured for type: " + docType));

        int currentYear = LocalDate.now().getYear();

        if (seq.isYearReset() && seq.getCurrentYear() != null && seq.getCurrentYear() != currentYear) {
            seq.setNextNumber(1);
            seq.setCurrentYear(currentYear);
        }

        int number = seq.getNextNumber();
        seq.setNextNumber(number + 1);
        repo.save(seq);

        if (seq.isYearReset()) {
            return String.format("%s-%d-%04d", seq.getPrefix(), currentYear, number);
        }
        return String.format("%s-%04d", seq.getPrefix(), number);
    }
}
