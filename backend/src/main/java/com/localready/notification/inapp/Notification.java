package com.localready.notification.inapp;

import java.time.Instant;

import com.localready.notification.channel.Message;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One entry in a user's in-app list. Only "read" ever changes. */
@Entity
@Table(name = "notification")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long userId;
    private String subject;
    private String body;
    private String link;
    private Instant createdAt;
    private Instant readAt;       // null = unread

    /** For JPA only. */
    protected Notification() {
    }

    Notification(long userId, Message message, Instant now) {
        this.userId = userId;
        this.subject = message.subject();
        this.body = message.body();
        this.link = message.link();
        this.createdAt = now;
    }

    /** Reading twice keeps the first time. */
    void markRead(Instant now) {
        if (readAt == null) {
            readAt = now;
        }
    }

    public Long id() { return id; }
    public long userId() { return userId; }
    public String subject() { return subject; }
    public String body() { return body; }
    public String link() { return link; }
    public Instant createdAt() { return createdAt; }
    public boolean read() { return readAt != null; }
}
