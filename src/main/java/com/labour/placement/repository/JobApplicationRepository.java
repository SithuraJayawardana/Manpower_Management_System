package com.labour.placement.repository;
import com.labour.placement.model.JobApplication;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface JobApplicationRepository extends JpaRepository<JobApplication,Long> {
    boolean existsByRequisition_IdAndLabourer_Id(Long jobId,Long workerId);
    boolean existsByRequisition_Id(Long jobId);
    boolean existsByLabourer_Id(Long workerId);
    boolean existsByRequisition_IdAndStatus(Long jobId,String status);
    List<JobApplication> findByLabourer_IdOrderByIdDesc(Long workerId);
    List<JobApplication> findByRequisition_IdOrderByIdDesc(Long jobId);
    @Query("select a.requisition.id from JobApplication a where a.id=:id") Optional<Long> jobId(@Param("id") Long id);
}
