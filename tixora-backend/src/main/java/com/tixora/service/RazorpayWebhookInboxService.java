package com.tixora.service;

import com.tixora.entity.RazorpayWebhookEvent;
import com.tixora.repository.RazorpayWebhookEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class RazorpayWebhookInboxService {
    private static final int MAX_ATTEMPTS = 10;
    private final RazorpayWebhookEventRepository repository;
    public RazorpayWebhookInboxService(RazorpayWebhookEventRepository repository) { this.repository = repository; }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void accept(String eventId, String eventType, String rawPayload) {
        if (repository.existsByEventId(eventId)) return;
        // The unique event_id constraint is the final concurrency guard. If two
        // deliveries race, the losing request returns an error and Razorpay can retry;
        // the next delivery will observe the already-persisted event ID.
        repository.saveAndFlush(new RazorpayWebhookEvent(eventId, eventType, rawPayload));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<ClaimedEvent> claimNext() {
        LocalDateTime now = LocalDateTime.now();
        Optional<RazorpayWebhookEvent> candidate = repository.lockNextPending(RazorpayWebhookEvent.Status.PENDING, now);
        if (candidate.isEmpty()) candidate = repository.lockStaleProcessing(RazorpayWebhookEvent.Status.PROCESSING, now.minusMinutes(15));
        if (candidate.isEmpty()) return Optional.empty();
        RazorpayWebhookEvent event = candidate.get();
        event.markProcessing();
        return Optional.of(new ClaimedEvent(event.getId(), event.getEventType(), event.getPayload(), event.getAttemptCount()));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markProcessed(Long id) {
        RazorpayWebhookEvent event = repository.findById(id).orElseThrow();
        event.markProcessed();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markRetry(Long id, Exception failure) {
        RazorpayWebhookEvent event = repository.findById(id).orElseThrow();
        String message = failure.getClass().getSimpleName() + ": " + failure.getMessage();
        event.markRetry(message, MAX_ATTEMPTS);
    }

    public record ClaimedEvent(Long id, String eventType, String payload, int attemptCount) {}
}
