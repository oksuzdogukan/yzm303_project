package com.localready.notification;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.localready.assessment.Assessment;
import com.localready.assessment.port.AssessmentNotifier;
import com.localready.notification.channel.Notice;

/**
 * Tells the companies about assessment events.
 *
 * <p>AssessmentService calls these methods inside its transaction. Sending there would be wrong
 * twice: a failed insert would roll back the reviewer's decision even if the exception is caught,
 * and a mail cannot be taken back if the transaction fails later. So the methods only publish
 * an event, and {@link #send} runs after the commit.
 */
@Component
public class AssessmentNotifications implements AssessmentNotifier {

    private final ApplicationEventPublisher events;
    private final NotificationService notifications;

    public AssessmentNotifications(ApplicationEventPublisher events, NotificationService notifications) {
        this.events = events;
        this.notifications = notifications;
    }

    @Override
    public void decided(Assessment a) {
        publish(a.supplierId(), a, "Decision on application #" + a.id(), a.decisionSummary().orElse("Decision made"));
    }

    @Override
    public void changesRequested(Assessment a) {
        publish(a.supplierId(), a, "Changes requested for application #" + a.id(), a.changeRequestNote().orElse(""));
    }

    /** Both sides are told (FR-11). */
    @Override
    public void suspended(Assessment a) {
        String subject = "Qualification suspended: application #" + a.id();
        String reason = a.suspendReason().orElse("");
        publish(a.supplierId(), a, subject, reason);
        publish(a.buyerOrganizationId(), a, subject, reason);
    }

    private void publish(long organizationId, Assessment a, String subject, String text) {
        events.publishEvent(new Requested(organizationId, new Notice(subject, text, "/assessments/" + a.id())));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void send(Requested event) {
        notifications.notifyOrganization(event.organizationId(), event.notice());
    }

    /** Holds plain values, not the assessment, so nothing is read from the entity after the commit. */
    record Requested(long organizationId, Notice notice) {
    }
}
