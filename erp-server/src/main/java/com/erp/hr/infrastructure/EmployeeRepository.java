package com.erp.hr.infrastructure;

import com.erp.hr.domain.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    Optional<Employee> findByCompanyIdAndIdAndDeletedFalse(UUID companyId, UUID id);

    Optional<Employee> findByCompanyIdAndEmpNumberAndDeletedFalse(UUID companyId, String empNumber);

    Page<Employee> findByCompanyIdAndDeletedFalse(UUID companyId, Pageable pageable);

    @Query("""
            SELECT e FROM Employee e
            WHERE e.companyId = :companyId
              AND e.deleted = false
              AND (:type IS NULL OR e.type = :type)
              AND (:status IS NULL OR e.status = :status)
              AND (:projectSiteId IS NULL OR e.projectSiteId = :projectSiteId)
              AND (:search IS NULL
                   OR LOWER(e.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.lastName)  LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.empNumber) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY e.empNumber ASC
            """)
    Page<Employee> search(@Param("companyId") UUID companyId,
                          @Param("type") String type,
                          @Param("status") String status,
                          @Param("projectSiteId") UUID projectSiteId,
                          @Param("search") String search,
                          Pageable pageable);

    List<Employee> findByCompanyIdAndProjectSiteIdAndDeletedFalse(UUID companyId, UUID projectSiteId);

    List<Employee> findByCompanyIdAndTypeAndStatusAndDeletedFalse(UUID companyId, String type, String status);
}
