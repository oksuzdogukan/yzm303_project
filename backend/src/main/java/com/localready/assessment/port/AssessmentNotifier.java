package com.localready.assessment.port;

import com.localready.assessment.Assessment;

/**
 * Tells interested parties that something happened to an assessment.
 * The notification module implements this with its Abstract Factory (e-mail, in-app).
 *
 * <p>AssessmentService accepts any number of notifiers, including none.
 *
 * <p>Contract: implementations must not throw. They run inside the assessment's transaction,
 * so an exception (e.g. the mail server is down) would roll back the reviewer's decision.
 * Log the failure, or store the notification and send it later.
 */
public interface AssessmentNotifier {

    void decided(Assessment assessment);

    void changesRequested(Assessment assessment);

    void suspended(Assessment assessment);
}
