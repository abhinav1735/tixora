package com.tixora.controller;

import com.tixora.service.RazorpaySignatureService;
import com.tixora.service.RazorpayWebhookService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RazorpayWebhookControllerTest {

    @Test
    void rejectsInvalidWebhookSignatureWithoutProcessingEvent() {
        RazorpaySignatureService signatureService = mock(RazorpaySignatureService.class);
        RazorpayWebhookService webhookService = mock(RazorpayWebhookService.class);
        RazorpayWebhookController controller =
                new RazorpayWebhookController(signatureService, webhookService);
        byte[] body = "{\"event\":\"payment.captured\"}".getBytes();

        when(signatureService.verifyWebhookSignature(body, "bad-signature")).thenReturn(false);

        ResponseEntity<Void> response = controller.receive("bad-signature", "evt_1", body);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        verifyNoInteractions(webhookService);
    }

    @Test
    void processesWebhookOnlyAfterSignatureVerification() {
        RazorpaySignatureService signatureService = mock(RazorpaySignatureService.class);
        RazorpayWebhookService webhookService = mock(RazorpayWebhookService.class);
        RazorpayWebhookController controller =
                new RazorpayWebhookController(signatureService, webhookService);
        byte[] body = "{\"event\":\"payment.captured\"}".getBytes();

        when(signatureService.verifyWebhookSignature(body, "valid-signature")).thenReturn(true);

        ResponseEntity<Void> response = controller.receive("valid-signature", "evt_2", body);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(webhookService).process("evt_2", body);
    }
}
