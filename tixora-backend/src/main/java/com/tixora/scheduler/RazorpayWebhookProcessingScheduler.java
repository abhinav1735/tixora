package com.tixora.scheduler;

import com.tixora.service.RazorpayWebhookInboxService;
import com.tixora.service.RazorpayWebhookService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.Optional;

@Component
public class RazorpayWebhookProcessingScheduler {
    private static final Logger log = LoggerFactory.getLogger(RazorpayWebhookProcessingScheduler.class);
    private final RazorpayWebhookInboxService inbox;
    private final RazorpayWebhookService processor;
    public RazorpayWebhookProcessingScheduler(RazorpayWebhookInboxService inbox, RazorpayWebhookService processor) {
        this.inbox = inbox; this.processor = processor;
    }

    @Scheduled(fixedDelayString = "${tixora.webhook.processing-interval:3000}")
    public void processNext() {
        // Bound each tick to one event. The claim transaction commits before any external call.
        Optional<RazorpayWebhookInboxService.ClaimedEvent> claimed = inbox.claimNext();
        if (claimed.isEmpty()) return;
        var event = claimed.get();
        try {
            processor.processClaimed(event.eventType(), event.payload());
            inbox.markProcessed(event.id());
        } catch (Exception failure) {
            log.error("Razorpay webhook processing failed. eventId={}, type={}, attempt={}",
                    event.id(), event.eventType(), event.attemptCount() + 1, failure);
            inbox.markRetry(event.id(), failure);
        }
    }
}
