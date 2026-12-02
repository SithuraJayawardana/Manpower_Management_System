package com.labour.placement.repository;

import com.labour.placement.model.Requisition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RequisitionRepository extends JpaRepository<Requisition, Long> {
    java.util.List<Requisition> findByOrganization_IdOrderByIdDesc(Long organizationId);
    java.util.List<Requisition> findByStatusInAndStartDateGreaterThanEqualOrderByIdDesc(java.util.Collection<String> statuses, java.time.LocalDate today);
    boolean existsByOrganization_Id(Long organizationId);
}
