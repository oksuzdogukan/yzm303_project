package com.localready.assessment;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {

    List<Assessment> findBySupplierIdOrderByIdDesc(long supplierId);

    List<Assessment> findByBuyerOrganizationIdOrderByIdDesc(long buyerOrganizationId);

    List<Assessment> findAllByOrderByIdDesc();

    List<Assessment> findBySupplierIdAndStatus(long supplierId, AssessmentStatus status);

    boolean existsBySupplierIdAndCriteriaVersionIdAndStatusNot(long supplierId, long criteriaVersionId,
                                                                AssessmentStatus status);
}
