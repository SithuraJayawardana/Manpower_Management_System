package com.labour.placement.repository;

import com.labour.placement.model.Requisition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RequisitionRepository extends JpaRepository<Requisition, Long> {
    java.util.List<Requisition> findByOrganization_IdOrderByIdDesc(Long organizationId);
    java.util.List<Requisition> findByStatusInAndStartDateGreaterThanEqualOrderByIdDesc(java.util.Collection<String> statuses, java.time.LocalDate today);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select j from Requisition j where j.id=:id")
    java.util.Optional<Requisition> lockById(@org.springframework.data.repository.query.Param("id") Long id);
    boolean existsByOrganization_Id(Long organizationId);
}
