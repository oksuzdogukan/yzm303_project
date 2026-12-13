package com.localready.criteria;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

interface CriteriaVersionRepository extends JpaRepository<CriteriaSetVersion, Long> {
    Optional<CriteriaSetVersion> findByIdAndCriteriaSet_Id(Long id, Long setId);

    @Query("select v.criteriaSet.buyerOrganizationId from CriteriaSetVersion v where v.id = :id")
    Optional<Long> ownerOf(@Param("id") long id);

    @Query(value = """
        select (v.status = 'PUBLISHED' and not s.archived and not exists (
            select 1 from criteria_set_versions newer
            where newer.criteria_set_id = v.criteria_set_id
              and newer.status = 'PUBLISHED'
              and newer.version_number > v.version_number
        ))
        from criteria_set_versions v join criteria_sets s on s.id = v.criteria_set_id
        where v.id = :id
        """, nativeQuery = true)
    Optional<Boolean> availableForApplication(@Param("id") long id);
}
