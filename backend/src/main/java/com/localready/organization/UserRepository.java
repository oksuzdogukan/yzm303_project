package com.localready.organization;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    List<User> findByOrganization_IdOrderByFullNameAsc(Long organizationId);

    List<User> findByOrganization_IdAndEnabledTrueOrderByIdAsc(Long organizationId);
}
