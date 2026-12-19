package com.localready.notification.web;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.localready.notification.inapp.Notification;
import com.localready.notification.inapp.NotificationInbox;
import com.localready.shared.security.CurrentUserProvider;

/** The logged-in user's own in-app notifications. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    record Item(Long id, String subject, String body, String link, Instant createdAt, boolean read) {

        static Item of(Notification n) {
            return new Item(n.id(), n.subject(), n.body(), n.link(), n.createdAt(), n.read());
        }
    }

    private final NotificationInbox inbox;
    private final CurrentUserProvider users;

    public NotificationController(NotificationInbox inbox, CurrentUserProvider users) {
        this.inbox = inbox;
        this.users = users;
    }

    /** The newest 50, newest first. */
    @GetMapping
    public List<Item> list() {
        return inbox.of(users.current().userId()).stream().map(Item::of).toList();
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@PathVariable long id) {
        inbox.markRead(id, users.current().userId());
    }
}
