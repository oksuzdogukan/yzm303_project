package com.localready.criteria;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;

interface CriteriaSetRepository extends JpaRepository<CriteriaSet,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CriteriaSet c where c.id = :id")
    Optional<CriteriaSet> lockById(@Param("id") long id);
    List<CriteriaSet> findByArchivedFalseOrderByIdAsc();
    List<CriteriaSet> findByBuyerOrganizationIdOrderByIdAsc(Long buyerOrganizationId);
}
