package com.tixora.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "razorpay_webhook_events",
        uniqueConstraints = @UniqueConstraint(name = "uk_razorpay_webhook_event_id", columnNames = "event_id"),
        indexes = {
                @Index(name = "idx_razorpay_webhook_received_at", columnList = "received_at"),
                @Index(name = "idx_razorpay_webhook_status_retry", columnList = "status,next_attempt_at")
        })
public class RazorpayWebhookEvent {
    public enum Status { PENDING, PROCESSING, PROCESSED, FAILED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "event_id", nullable = false, length = 100, updatable = false)
    private String eventId;
    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;
    @Lob @Column(name = "payload")
    private String payload;
    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false, length = 20)
    private Status status;
    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;
    @Column(name = "last_error", length = 2000)
    private String lastError;
    @Column(name = "received_at", nullable = false, updatable = false)
    private LocalDateTime receivedAt;
    @Column(name = "next_attempt_at", nullable = false)
    private LocalDateTime nextAttemptAt;
    @Column(name = "processing_started_at")
    private LocalDateTime processingStartedAt;
    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    protected RazorpayWebhookEvent() {}

    public RazorpayWebhookEvent(String eventId, String eventType, String payload) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.payload = payload;
        this.status = Status.PENDING;
        this.receivedAt = LocalDateTime.now();
        this.nextAttemptAt = this.receivedAt;
    }
    public void markProcessing() { status = Status.PROCESSING; processingStartedAt = LocalDateTime.now(); }
    public void markProcessed() { status = Status.PROCESSED; processedAt = LocalDateTime.now(); processingStartedAt = null; lastError = null; }
    public void markRetry(String error, int maxAttempts) {
        attemptCount++;
        lastError = error == null ? "Unknown processing error" : error.substring(0, Math.min(error.length(), 2000));
        processingStartedAt = null;
        if (attemptCount >= maxAttempts) status = Status.FAILED;
        else { status = Status.PENDING; nextAttemptAt = LocalDateTime.now().plusSeconds(Math.min(300L, 5L * attemptCount)); }
    }
    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public String getPayload() { return payload; }
    public Status getStatus() { return status; }
    public int getAttemptCount() { return attemptCount; }
    public String getLastError() { return lastError; }
    public LocalDateTime getReceivedAt() { return receivedAt; }
}
