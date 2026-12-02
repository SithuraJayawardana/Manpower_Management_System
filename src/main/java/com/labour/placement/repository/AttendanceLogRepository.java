package com.labour.placement.repository;
import com.labour.placement.model.AttendanceLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface AttendanceLogRepository extends JpaRepository<AttendanceLog, Long> {
    List<AttendanceLog> findByPlacement_IdOrderByWorkDateAsc(Long placementId);
    Optional<AttendanceLog> findByPlacement_IdAndWorkDate(Long placementId, LocalDate workDate);
}
