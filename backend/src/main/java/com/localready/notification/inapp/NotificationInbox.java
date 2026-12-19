package com.localready.notification.inapp;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.localready.notification.channel.Message;
import com.localready.shared.security.ForbiddenException;

/** The in-app notification lists of all users. */
@Service
public class NotificationInbox {

    private final NotificationRepository notifications;
    private final Clock clock;

    public NotificationInbox(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    /**
     * Always its own transaction. It is called right after the assessment's transaction was
     * committed; joining that finished transaction would silently save nothing.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void add(long userId, Message message) {
        notifications.save(new Notification(userId, message, clock.instant()));
    }

    /** The newest 50, newest first. */
    @Transactional(readOnly = true)
    public List<Notification> of(long userId) {
        return notifications.findTop50ByUserIdOrderByIdDesc(userId);
    }

    /** Users may only mark their own notifications. */
    @Transactional
    public void markRead(long id, long userId) {
        Notification notification = notifications.findById(id).orElseThrow(() -> new NotificationNotFoundException(id));
        if (notification.userId() != userId) {
            throw new ForbiddenException("Not your notification");
        }
        notification.markRead(clock.instant());
    }
}
