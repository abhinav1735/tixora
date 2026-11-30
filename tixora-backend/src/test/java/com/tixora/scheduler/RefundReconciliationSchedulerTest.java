package com.tixora.scheduler;

import com.tixora.entity.Payment;
import com.tixora.entity.PaymentStatus;
import com.tixora.repository.PaymentRepository;
import com.tixora.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.*;

class RefundReconciliationSchedulerTest {

    private PaymentRepository paymentRepository;
    private PaymentService paymentService;
    private RefundReconciliationScheduler scheduler;

    @BeforeEach
    void setUp() {
        paymentRepository = mock(PaymentRepository.class);
        paymentService = mock(PaymentService.class);
        scheduler = new RefundReconciliationScheduler(
                paymentRepository, paymentService);
    }

    @Test
    void reconcilesEveryPendingRefund() {
        Payment first = mock(Payment.class);
        Payment second = mock(Payment.class);
        Long firstId = 201L;
        Long secondId = 202L;
        when(first.getId()).thenReturn(firstId);
        when(second.getId()).thenReturn(secondId);

        when(paymentRepository.findAllByStatusOrderByRefundInitiatedAtAsc(
                PaymentStatus.REFUND_PENDING))
                .thenReturn(List.of(first, second));

        scheduler.reconcilePendingRefunds();

        verify(paymentService).reconcileRefund(firstId);
        verify(paymentService).reconcileRefund(secondId);
    }

    @Test
    void doesNothingWhenThereAreNoPendingRefunds() {
        when(paymentRepository.findAllByStatusOrderByRefundInitiatedAtAsc(
                PaymentStatus.REFUND_PENDING))
                .thenReturn(List.of());

        scheduler.reconcilePendingRefunds();

        verifyNoInteractions(paymentService);
    }

    @Test
    void continuesWithNextRefundWhenOneReconciliationThrows() {
        Payment first = mock(Payment.class);
        Payment second = mock(Payment.class);
        Long firstId = 101L;
        Long secondId = 102L;
        when(first.getId()).thenReturn(firstId);
        when(second.getId()).thenReturn(secondId);

        when(paymentRepository.findAllByStatusOrderByRefundInitiatedAtAsc(
                PaymentStatus.REFUND_PENDING))
                .thenReturn(List.of(first, second));

        doThrow(new IllegalStateException("temporary gateway issue"))
                .when(paymentService).reconcileRefund(firstId);

        scheduler.reconcilePendingRefunds();

        verify(paymentService).reconcileRefund(firstId);
        verify(paymentService).reconcileRefund(secondId);
    }
}
