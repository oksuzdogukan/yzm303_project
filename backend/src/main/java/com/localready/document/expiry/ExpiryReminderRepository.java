package com.localready.document.expiry;

import org.springframework.data.jpa.repository.JpaRepository;

interface ExpiryReminderRepository extends JpaRepository<ExpiryReminder, Long> {

    boolean existsByDocumentIdAndThresholdDays(long documentId, int thresholdDays);
}
