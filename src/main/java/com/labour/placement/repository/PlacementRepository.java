package com.labour.placement.repository;

import com.labour.placement.model.Placement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PlacementRepository extends JpaRepository<Placement, Long> {
    java.util.List<Placement> findByLabourer_User_UsernameOrderByIdDesc(String username);
    java.util.List<Placement> findByRequisition_Organization_User_UsernameOrderByIdDesc(String username);
    @org.springframework.data.jpa.repository.Query("select p.requisition.id from Placement p where p.id=:id")
    java.util.Optional<Long> jobId(@org.springframework.data.repository.query.Param("id") Long id);
    long countByRequisition_IdAndStatus(Long jobId,String status);
    @org.springframework.data.jpa.repository.Query("select count(p) from Placement p where p.requisition.id = :jobId and p.status in ('ACTIVE', 'COMPLETED')")
    long countFulfilledVacancies(@org.springframework.data.repository.query.Param("jobId") Long jobId);
    boolean existsByRequisition_Id(Long requisitionId);
    boolean existsByLabourer_Id(Long labourerId);
    boolean existsByLabourer_IdAndStatus(Long labourerId, String status);
}
