package com.erp.procurement.application;

import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import com.erp.procurement.SupplierBalancePort;
import com.erp.procurement.domain.Supplier;
import com.erp.procurement.infrastructure.SupplierRepository;
import com.erp.procurement.web.dto.CreateSupplierRequest;
import com.erp.procurement.web.dto.SupplierDto;
import com.erp.procurement.web.dto.SupplierListItemDto;
import com.erp.procurement.web.dto.UpdateSupplierRequest;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SupplierService implements SupplierBalancePort {

    private final SupplierRepository supplierRepository;
    private final PlatformApi platformApi;

    @HasPermission("procurement:manage_suppliers")
    @Transactional
    public SupplierDto createSupplier(CreateSupplierRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        if (supplierRepository.findByCompanyIdAndCode(companyId, request.code()).isPresent()) {
            throw new IllegalArgumentException("Supplier code '" + request.code() + "' already exists");
        }

        Supplier supplier = new Supplier();
        supplier.setCompanyId(companyId);
        supplier.setCode(request.code());
        supplier.setName(request.name());
        supplier.setContactPerson(request.contactPerson());
        supplier.setPhone(request.phone());
        supplier.setEmail(request.email());
        supplier.setAddress(request.address());
        supplier.setPaymentTerms(request.paymentTerms() != null ? request.paymentTerms() : "cash");
        supplier.setCreditLimit(request.creditLimit());
        supplier.setCreditDays(request.creditDays() != null ? request.creditDays() : 30);
        supplier.setRatingNotes(request.ratingNotes());
        supplier.setCreatedBy(platformApi.getCurrentUserId());
        supplier.setUpdatedBy(platformApi.getCurrentUserId());

        return toDto(supplierRepository.save(supplier));
    }

    @HasPermission("procurement:manage_suppliers")
    @Transactional
    public SupplierDto updateSupplier(UUID id, UpdateSupplierRequest request) {
        Supplier supplier = findOwned(id);

        if (request.name() != null)         supplier.setName(request.name());
        if (request.contactPerson() != null) supplier.setContactPerson(request.contactPerson());
        if (request.phone() != null)         supplier.setPhone(request.phone());
        if (request.email() != null)         supplier.setEmail(request.email());
        if (request.address() != null)       supplier.setAddress(request.address());
        if (request.paymentTerms() != null)  supplier.setPaymentTerms(request.paymentTerms());
        if (request.creditLimit() != null)   supplier.setCreditLimit(request.creditLimit());
        if (request.creditDays() != null)    supplier.setCreditDays(request.creditDays());
        if (request.ratingNotes() != null)   supplier.setRatingNotes(request.ratingNotes());
        if (request.status() != null)        supplier.setStatus(request.status());
        supplier.setUpdatedBy(platformApi.getCurrentUserId());

        return toDto(supplierRepository.save(supplier));
    }

    @HasPermission("procurement:manage_suppliers")
    @Transactional
    public void deactivateSupplier(UUID id) {
        Supplier supplier = findOwned(id);
        supplier.setDeleted(true);
        supplierRepository.save(supplier);
    }

    @Transactional(readOnly = true)
    public SupplierDto getSupplier(UUID id) {
        return toDto(findOwned(id));
    }

    @Transactional(readOnly = true)
    public Page<SupplierListItemDto> listSuppliers(String search, String status, Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();

        Specification<Supplier> spec = (root, query, cb) -> cb.equal(root.get("companyId"), companyId);

        if (status != null && !status.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("code")), pattern),
                    cb.like(cb.lower(root.get("contactPerson")), pattern)
            ));
        }

        return supplierRepository.findAll(spec, pageable).map(this::toListItem);
    }

    @Transactional
    public void updateOutstandingBalance(UUID supplierId, BigDecimal delta) {
        Supplier supplier = findOwned(supplierId);
        BigDecimal current = supplier.getOutstandingBalance() != null
                ? supplier.getOutstandingBalance() : BigDecimal.ZERO;
        supplier.setOutstandingBalance(current.add(delta));
        supplierRepository.save(supplier);
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private Supplier findOwned(UUID id) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Supplier not found: " + id));
        if (!supplier.getCompanyId().equals(platformApi.getCurrentCompanyId())) {
            throw new EntityNotFoundException("Supplier not found: " + id);
        }
        return supplier;
    }

    private SupplierDto toDto(Supplier s) {
        return new SupplierDto(
                s.getId(), s.getCompanyId(), s.getCode(), s.getName(),
                s.getContactPerson(), s.getPhone(), s.getEmail(), s.getAddress(),
                s.getPaymentTerms(), s.getCreditLimit(), s.getCreditDays(),
                s.getOutstandingBalance(), s.getRatingNotes(), s.getStatus(),
                s.getCreatedAt(), s.getUpdatedAt());
    }

    private SupplierListItemDto toListItem(Supplier s) {
        return new SupplierListItemDto(
                s.getId(), s.getCode(), s.getName(),
                s.getContactPerson(), s.getPhone(), s.getEmail(),
                s.getPaymentTerms(), s.getOutstandingBalance(), s.getStatus());
    }
}
