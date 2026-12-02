package com.labour.placement.repository;

import com.labour.placement.model.Placement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PlacementRepository extends JpaRepository<Placement, Long> {
    long countByRequisition_IdAndStatus(Long jobId,String status);
    boolean existsByRequisition_Id(Long requisitionId);
    boolean existsByLabourer_Id(Long labourerId);
    boolean existsByLabourer_IdAndStatus(Long labourerId, String status);
}
