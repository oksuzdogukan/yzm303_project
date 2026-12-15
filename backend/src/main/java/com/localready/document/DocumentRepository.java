package com.localready.document;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findBySupplierIdOrderByIdDesc(long supplierId);
}
