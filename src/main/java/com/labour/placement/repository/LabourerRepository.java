package com.labour.placement.repository;
import com.labour.placement.model.Labourer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
public interface LabourerRepository extends JpaRepository<Labourer, Long> {
    Optional<Labourer> findByUser_Username(String username);
    @Query("select distinct w from Labourer w where w.user is not null and (:status is null or w.status = :status) and (:skillId is null or exists (select s.id from Labourer x join x.skills s where x.id = w.id and s.id = :skillId)) order by w.id")
    List<Labourer> search(@Param("status") String status, @Param("skillId") Long skillId);
}
