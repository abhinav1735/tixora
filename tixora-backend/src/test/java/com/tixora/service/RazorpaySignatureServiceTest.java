package com.tixora.service;

import com.tixora.config.RazorpayProperties;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class RazorpaySignatureServiceTest {

    private static String hmac(String secret, byte[] payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload));
    }

    @Test
    void verifiesValidPaymentSignature() throws Exception {
        RazorpaySignatureService service = new RazorpaySignatureService(
                new RazorpayProperties("key", "payment-secret", "webhook-secret"));

        String signature = hmac("payment-secret", "order_123|pay_456".getBytes(StandardCharsets.UTF_8));

        assertTrue(service.verifySignature("order_123", "pay_456", signature));
    }

    @Test
    void rejectsInvalidPaymentSignature() {
        RazorpaySignatureService service = new RazorpaySignatureService(
                new RazorpayProperties("key", "payment-secret", "webhook-secret"));

        assertFalse(service.verifySignature("order_123", "pay_456", "invalid"));
        assertFalse(service.verifySignature(null, "pay_456", "a".repeat(64)));
    }

    @Test
    void verifiesWebhookSignatureAgainstExactRawBody() throws Exception {
        RazorpaySignatureService service = new RazorpaySignatureService(
                new RazorpayProperties("key", "payment-secret", "webhook-secret"));
        byte[] rawBody = "{\"event\":\"payment.captured\"}".getBytes(StandardCharsets.UTF_8);
        String signature = hmac("webhook-secret", rawBody);

        assertTrue(service.verifyWebhookSignature(rawBody, signature));
        assertFalse(service.verifyWebhookSignature(
                "{\"event\":\"payment.failed\"}".getBytes(StandardCharsets.UTF_8), signature));
    }

    @Test
    void rejectsMissingOrMalformedWebhookSignature() {
        RazorpaySignatureService service = new RazorpaySignatureService(
                new RazorpayProperties("key", "payment-secret", "webhook-secret"));

        assertFalse(service.verifyWebhookSignature(new byte[]{1}, null));
        assertFalse(service.verifyWebhookSignature(new byte[0], "a".repeat(64)));
        assertFalse(service.verifyWebhookSignature(new byte[]{1}, "not-hex"));
    }
}
