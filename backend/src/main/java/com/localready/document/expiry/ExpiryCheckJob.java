package com.localready.document.expiry;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.localready.assessment.Assessment;
import com.localready.assessment.AssessmentService;
import com.localready.assessment.port.CriteriaVersionProvider;
import com.localready.document.Document;
import com.localready.document.DocumentService;
import com.localready.evaluation.DocumentFact;
import com.localready.notification.NotificationService;
import com.localready.notification.channel.Notice;

/**
 * The daily expiry check (FR-11):
 * <ol>
 *   <li>reminds suppliers 30, 7 and 1 days before a current document expires, once per threshold (TC-19);</li>
 *   <li>suspends a qualified assessment when a mandatory document has expired (TC-20).
 *       {@link AssessmentService#suspend} tells both sides.</li>
 * </ol>
 * One failing document or supplier is logged and does not stop the others.
 * A missed day is caught up: the reminder is sent for the nearest threshold not sent yet.
 */
@Component
public class ExpiryCheckJob {

    /** Thresholds in days, smallest first (FR-11). */
    static final List<Integer> REMINDER_DAYS = List.of(1, 7, 30);

    private static final Logger log = LoggerFactory.getLogger(ExpiryCheckJob.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final DocumentService documents;
    private final ExpiryReminderRepository reminders;
    private final NotificationService notifications;
    private final AssessmentService assessments;
    private final CriteriaVersionProvider criteria;
    private final Clock clock;

    public ExpiryCheckJob(DocumentService documents, ExpiryReminderRepository reminders,
                          NotificationService notifications, AssessmentService assessments,
                          CriteriaVersionProvider criteria, Clock clock) {
        this.documents = documents;
        this.reminders = reminders;
        this.notifications = notifications;
        this.assessments = assessments;
        this.criteria = criteria;
        this.clock = clock;
    }

    /** When: {@code app.expiry-check.cron} (every day at 06:00); "-" turns it off. */
    @Scheduled(cron = "${app.expiry-check.cron}")
    public void runDaily() {
        run(LocalDate.now(clock));
    }

    /** Safe to run more than once a day. */
    public void run(LocalDate today) {
        sendReminders(today);
        suspendExpired(today);
    }

    private void sendReminders(LocalDate today) {
        int longest = REMINDER_DAYS.getLast();
        for (Document document : documents.currentExpiringBetween(today, today.plusDays(longest))) {
            try {
                remind(document, today);
            } catch (RuntimeException e) {
                log.error("Expiry reminder for document {} failed", document.id(), e);
            }
        }
    }

    private void remind(Document document, LocalDate today) {
        int daysLeft = (int) ChronoUnit.DAYS.between(today, document.expiryDate());
        int threshold = REMINDER_DAYS.stream().filter(days -> daysLeft <= days).findFirst().orElseThrow();
        if (reminders.existsByDocumentIdAndThresholdDays(document.id(), threshold)) {
            return;
        }
        // Recorded before sending: if the job runs twice at the same moment, the unique key stops the second.
        reminders.save(new ExpiryReminder(document.id(), threshold, clock.instant()));
        notifications.notifyOrganization(document.supplierId(), reminderNotice(document, daysLeft));
    }

    static Notice reminderNotice(Document document, int daysLeft) {
        String subject = "Document expires " + whenText(daysLeft) + ": " + document.typeCode();
        String text = "Your " + document.typeCode() + " document expires on " + DATE.format(document.expiryDate())
                + ". Upload a renewed document to keep your qualifications.";
        return new Notice(subject, text, "/documents");
    }

    private static String whenText(int daysLeft) {
        if (daysLeft == 0) {
            return "today";
        }
        if (daysLeft == 1) {
            return "in 1 day";
        }
        return "in " + daysLeft + " days";
    }

    private void suspendExpired(LocalDate today) {
        for (long supplierId : documents.suppliersWithExpiryBefore(today)) {
            try {
                checkSupplier(supplierId, today);
            } catch (RuntimeException e) {
                log.error("Expiry check for supplier {} failed", supplierId, e);
            }
        }
    }

    private void checkSupplier(long supplierId, LocalDate today) {
        List<DocumentFact> current = documents.currentOf(supplierId).stream()
                .map(document -> new DocumentFact(document.id(), document.typeCode(),
                        document.issueDate(), document.expiryDate()))
                .toList();
        for (Assessment assessment : assessments.qualifiedOf(supplierId)) {
            Optional<String> reason = ExpiredMandatoryDocument.reasonToSuspend(
                    criteria.requirementsOf(assessment.criteriaVersionId()), current, today);
            reason.ifPresent(text -> assessments.suspend(assessment.id(), text, null));
        }
    }
}
