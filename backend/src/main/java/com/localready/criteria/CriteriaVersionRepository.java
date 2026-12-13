package com.localready.criteria;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
interface CriteriaVersionRepository extends JpaRepository<CriteriaSetVersion,Long> {
    Optional<CriteriaSetVersion> findByIdAndCriteriaSet_Id(Long id, Long setId);
}
