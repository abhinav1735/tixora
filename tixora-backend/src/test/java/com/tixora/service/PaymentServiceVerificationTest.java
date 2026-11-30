package com.tixora.service;

import com.tixora.dto.payment.RazorpayPaymentResponse;
import com.tixora.dto.payment.VerifyPaymentRequest;
import com.tixora.entity.Booking;
import com.tixora.entity.Payment;
import com.tixora.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceVerificationTest {

    private PaymentTransactionService transactionService;
    private PaymentRepository paymentRepository;
    private RazorpayApiService razorpayApiService;
    private RazorpaySignatureService signatureService;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        transactionService = mock(PaymentTransactionService.class);
        paymentRepository = mock(PaymentRepository.class);
        razorpayApiService = mock(RazorpayApiService.class);
        signatureService = mock(RazorpaySignatureService.class);

        paymentService = new PaymentService(
                transactionService, paymentRepository, razorpayApiService, signatureService);
    }

    private Payment paymentForBooking(String bookingReference) {
        Booking booking = mock(Booking.class);
        when(booking.getBookingReference()).thenReturn(bookingReference);
        Payment payment = mock(Payment.class);
        when(payment.getBooking()).thenReturn(booking);
        return payment;
    }

    @Test
    void rejectsInvalidSignatureBeforeCallingRazorpay() {
        Payment payment = paymentForBooking("booking-123");
        when(paymentRepository.findWithBookingByRazorpayOrderId("order-123"))
                .thenReturn(Optional.of(payment));
        when(signatureService.verifySignature("order-123", "pay-123", "bad-signature"))
                .thenReturn(false);

        VerifyPaymentRequest request =
                new VerifyPaymentRequest("order-123", "pay-123", "bad-signature");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.verifyPayment(request, "customer@example.com"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(transactionService).assertBookingOwnership(
                "booking-123", "customer@example.com");
        verifyNoInteractions(razorpayApiService);
        verify(transactionService, never()).completePaymentVerification(
                any(), anyString(), any(), anyString());
    }

    @Test
    void rejectsPaymentThatGatewayHasNotCaptured() {
        Payment payment = paymentForBooking("booking-456");
        when(paymentRepository.findWithBookingByRazorpayOrderId("order-456"))
                .thenReturn(Optional.of(payment));
        when(signatureService.verifySignature("order-456", "pay-456", "valid-signature"))
                .thenReturn(true);
        when(razorpayApiService.fetchPayment("pay-456"))
                .thenReturn(new RazorpayPaymentResponse(
                        "pay-456", "order-456", 66080L, "INR", "authorized", false));

        VerifyPaymentRequest request =
                new VerifyPaymentRequest("order-456", "pay-456", "valid-signature");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.verifyPayment(request, "customer@example.com"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(transactionService).assertBookingOwnership(
                "booking-456", "customer@example.com");
        verify(transactionService, never()).completePaymentVerification(
                any(), anyString(), any(), anyString());
    }
}
