package com.tixora.dto.admin;

import com.tixora.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminPaymentResponse(
        Long paymentId,
        String bookingReference,
        String customerName,
        String customerEmail,
        String movieTitle,
        String theatreName,
        String screenName,
        String razorpayOrderId,
        String razorpayPaymentId,
        String razorpayRefundId,
        String currency,
        BigDecimal paymentAmount,
        BigDecimal refundAmount,
        PaymentStatus status,
        boolean cancellationProcessed,
        String refundFailureReason,
        LocalDateTime refundInitiatedAt,
        LocalDateTime refundUpdatedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
