package com.localready.document;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findBySupplierIdOrderByIdDesc(long supplierId);

    List<Document> findByExpiryDateBetweenOrderByIdAsc(LocalDate from, LocalDate to);

    @Query("select distinct d.supplierId from Document d where d.expiryDate < :day order by d.supplierId")
    List<Long> suppliersWithExpiryBefore(LocalDate day);
}
