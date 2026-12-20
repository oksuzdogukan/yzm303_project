package com.localready.assessment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {

    List<Assessment> findBySupplierIdOrderByIdDesc(long supplierId);

    List<Assessment> findByBuyerOrganizationIdOrderByIdDesc(long buyerOrganizationId);

    List<Assessment> findAllByOrderByIdDesc();

    Optional<Assessment> findFirstBySupplierIdAndCriteriaVersionIdOrderByIdDesc(long supplierId, long criteriaVersionId);

    List<Assessment> findBySupplierIdAndStatus(long supplierId, AssessmentStatus status);

    boolean existsBySupplierIdAndCriteriaVersionIdAndStatusNot(long supplierId, long criteriaVersionId,
                                                                AssessmentStatus status);

    /** Is the document in the stored snapshot of an assessment between this buyer and this supplier? */
    @Query("""
            select count(a) > 0 from Assessment a join a.documentSnapshot s
            where a.buyerOrganizationId = :buyerOrganizationId
              and a.supplierId = :supplierId
              and s.documentId = :documentId
            """)
    boolean existsWithDocument(long buyerOrganizationId, long supplierId, long documentId);
}
