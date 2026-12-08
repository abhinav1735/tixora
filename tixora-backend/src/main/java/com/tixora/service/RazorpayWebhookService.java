package com.tixora.service;

import com.tixora.dto.payment.FailedPaymentRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class RazorpayWebhookService {
    private final ObjectMapper objectMapper;
    private final RazorpayWebhookInboxService inboxService;
    private final PaymentService paymentService;
    private final PaymentTransactionService paymentTransactionService;

    public RazorpayWebhookService(ObjectMapper objectMapper, RazorpayWebhookInboxService inboxService,
            PaymentService paymentService, PaymentTransactionService paymentTransactionService) {
        this.objectMapper = objectMapper;
        this.inboxService = inboxService;
        this.paymentService = paymentService;
        this.paymentTransactionService = paymentTransactionService;
    }

    /** Persists the verified event in its own committed transaction. No payment/gateway work runs here. */
    public void process(String eventId, byte[] rawBody) {
        if (eventId == null || eventId.isBlank() || eventId.length() > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing or invalid Razorpay event ID");
        JsonNode root = parse(rawBody);
        String eventType = text(root, "event");
        if (eventType == null || eventType.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing webhook event type");
        inboxService.accept(eventId, eventType, new String(rawBody, java.nio.charset.StandardCharsets.UTF_8));
    }

    /** Called by the scheduler after the inbox claim transaction has committed. */
    public void processClaimed(String eventType, String rawPayload) {
        JsonNode root = parse(rawPayload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        JsonNode payload = root.path("payload");
        switch (eventType) {
            case "payment.captured" -> processCaptured(payload);
            case "payment.failed" -> processFailed(payload);
            case "refund.created", "refund.processed", "refund.failed" -> processRefund(payload);
            default -> { /* Unknown event types are durably recorded and safely acknowledged. */ }
        }
    }

    private void processCaptured(JsonNode payload) {
        JsonNode entity = payload.path("payment").path("entity");
        String paymentId = text(entity, "id"), orderId = text(entity, "order_id"), currency = text(entity, "currency"), status = text(entity, "status");
        Long amount = longValue(entity, "amount");
        if (paymentId == null || orderId == null || amount == null || !"captured".equalsIgnoreCase(status))
            throw new IllegalArgumentException("Invalid payment.captured payload");
        paymentService.handleCapturedWebhook(orderId, paymentId, amount, currency);
    }

    private void processFailed(JsonNode payload) {
        JsonNode entity = payload.path("payment").path("entity");
        String paymentId = text(entity, "id"), orderId = text(entity, "order_id"), currency = text(entity, "currency"), status = text(entity, "status");
        Long amount = longValue(entity, "amount");
        if (paymentId == null || orderId == null || amount == null || currency == null || !"failed".equalsIgnoreCase(status))
            throw new IllegalArgumentException("Invalid payment.failed payload");
        paymentService.handleFailedPayment(new FailedPaymentRequest(orderId, paymentId));
    }

    private void processRefund(JsonNode payload) {
        JsonNode entity = payload.path("refund").path("entity");
        String refundId = text(entity, "id"), paymentId = text(entity, "payment_id"), status = text(entity, "status");
        Long amount = longValue(entity, "amount");
        if (refundId == null || paymentId == null || amount == null || status == null)
            throw new IllegalArgumentException("Invalid refund webhook payload");
        paymentTransactionService.handleRefundWebhook(paymentId, refundId, amount, status);
    }

    private JsonNode parse(byte[] rawBody) {
        try { return objectMapper.readTree(rawBody); }
        catch (Exception ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook JSON", ex); }
    }
    private String text(JsonNode node, String field) { JsonNode value = node.get(field); return value == null || value.isNull() ? null : value.asText(); }
    private Long longValue(JsonNode node, String field) { JsonNode value = node.get(field); return value == null || value.isNull() || !value.canConvertToLong() ? null : value.asLong(); }
}
