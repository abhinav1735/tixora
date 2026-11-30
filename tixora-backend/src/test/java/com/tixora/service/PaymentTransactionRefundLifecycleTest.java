package com.tixora.service;

import com.tixora.config.RazorpayProperties;
import com.tixora.dto.payment.RazorpayRefundResponse;
import com.tixora.entity.Payment;
import com.tixora.entity.PaymentStatus;
import com.tixora.repository.BookingRepository;
import com.tixora.repository.PaymentRepository;
import com.tixora.repository.SeatReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentTransactionRefundLifecycleTest {

    private PaymentRepository paymentRepository;
    private PaymentTransactionService service;
    private Payment payment;

    @BeforeEach
    void setUp() {
        BookingRepository bookingRepository = mock(BookingRepository.class);
        paymentRepository = mock(PaymentRepository.class);
        SeatReservationRepository seatReservationRepository =
                mock(SeatReservationRepository.class);
        RazorpayProperties razorpayProperties = mock(RazorpayProperties.class);

        service = new PaymentTransactionService(
                bookingRepository,
                paymentRepository,
                seatReservationRepository,
                razorpayProperties
        );

        payment = new Payment();
        payment.setAmount(new BigDecimal("660.80"));
        payment.setRefundAmount(new BigDecimal("594.72"));
        payment.setRazorpayPaymentId("pay_test_123");
        payment.setStatus(PaymentStatus.REFUND_PENDING);
    }

    @Test
    void completeRefundProcessedMarksPaymentRefunded() {
        when(paymentRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(payment));

        service.completeRefund(1L, refund("rfnd_1", 59472L, "processed"));

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals("rfnd_1", payment.getRazorpayRefundId());
        assertNull(payment.getRefundFailureReason());
        assertNotNull(payment.getRefundUpdatedAt());
    }

    @Test
    void completeRefundPendingKeepsPaymentPending() {
        when(paymentRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(payment));

        service.completeRefund(1L, refund("rfnd_2", 59472L, "pending"));

        assertEquals(PaymentStatus.REFUND_PENDING, payment.getStatus());
        assertEquals("rfnd_2", payment.getRazorpayRefundId());
        assertNull(payment.getRefundFailureReason());
    }

    @Test
    void completeRefundFailedMarksPaymentRefundFailed() {
        when(paymentRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(payment));

        service.completeRefund(1L, refund("rfnd_3", 59472L, "failed"));

        assertEquals(PaymentStatus.REFUND_FAILED, payment.getStatus());
        assertEquals("Razorpay reported that the refund failed.",
                payment.getRefundFailureReason());
    }

    @Test
    void completeRefundRejectsAmountMismatch() {
        when(paymentRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(payment));

        assertThrows(ResponseStatusException.class,
                () -> service.completeRefund(
                        1L, refund("rfnd_bad", 50000L, "processed")));

        assertEquals(PaymentStatus.REFUND_PENDING, payment.getStatus());
        assertNull(payment.getRazorpayRefundId());
    }

    @Test
    void completeRefundIsIdempotentWhenAlreadyRefunded() {
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRazorpayRefundId("rfnd_original");
        when(paymentRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(payment));

        service.completeRefund(1L, refund("rfnd_duplicate", 59472L, "processed"));

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals("rfnd_original", payment.getRazorpayRefundId());
    }

    @Test
    void refundWebhookProcessedMarksPaymentRefunded() {
        when(paymentRepository.findByRazorpayPaymentIdForUpdate("pay_test_123"))
                .thenReturn(Optional.of(payment));

        service.handleRefundWebhook("pay_test_123", "rfnd_hook_1",
                59472L, "processed");

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals("rfnd_hook_1", payment.getRazorpayRefundId());
    }

    @Test
    void refundWebhookFailedMarksPaymentRefundFailed() {
        when(paymentRepository.findByRazorpayPaymentIdForUpdate("pay_test_123"))
                .thenReturn(Optional.of(payment));

        service.handleRefundWebhook("pay_test_123", "rfnd_hook_2",
                59472L, "failed");

        assertEquals(PaymentStatus.REFUND_FAILED, payment.getStatus());
        assertNotNull(payment.getRefundFailureReason());
    }

    @Test
    void refundWebhookRejectsAmountMismatch() {
        when(paymentRepository.findByRazorpayPaymentIdForUpdate("pay_test_123"))
                .thenReturn(Optional.of(payment));

        assertThrows(ResponseStatusException.class,
                () -> service.handleRefundWebhook("pay_test_123",
                        "rfnd_hook_bad", 50000L, "processed"));

        assertEquals(PaymentStatus.REFUND_PENDING, payment.getStatus());
        assertNull(payment.getRazorpayRefundId());
    }

    @Test
    void refundWebhookRejectsUnsupportedStatus() {
        when(paymentRepository.findByRazorpayPaymentIdForUpdate("pay_test_123"))
                .thenReturn(Optional.of(payment));

        assertThrows(ResponseStatusException.class,
                () -> service.handleRefundWebhook("pay_test_123",
                        "rfnd_hook_unknown", 59472L, "unknown"));

        assertEquals(PaymentStatus.REFUND_PENDING, payment.getStatus());
    }

    private RazorpayRefundResponse refund(String id, long amount, String status) {
        return new RazorpayRefundResponse(
                id, "refund", amount, "INR", "pay_test_123",
                status, 1L, null
        );
    }
}
