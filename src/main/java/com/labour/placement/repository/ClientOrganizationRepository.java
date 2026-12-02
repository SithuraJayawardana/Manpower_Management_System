package com.labour.placement.repository;

import com.labour.placement.model.ClientOrganization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClientOrganizationRepository extends JpaRepository<ClientOrganization, Long> {
    java.util.Optional<ClientOrganization> findByUser_Username(String username);
    boolean existsByEmailAndIdNot(String email, Long id);
}
