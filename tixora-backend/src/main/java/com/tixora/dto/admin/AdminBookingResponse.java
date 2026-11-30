package com.tixora.dto.admin;

import com.tixora.entity.BookingStatus;
import com.tixora.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AdminBookingResponse(
        Long id, String bookingReference,
        String customerName, String customerEmail,
        Long showId, String movieTitle, String theatreName, String screenName,
        LocalDateTime showStartAt, LocalDateTime showEndAt,
        List<String> seats,
        BigDecimal ticketSubtotal, BigDecimal convenienceFeeAmount,
        BigDecimal gstAmount, BigDecimal totalAmount,
        BookingStatus bookingStatus, PaymentStatus paymentStatus,
        String razorpayOrderId, String razorpayPaymentId, String razorpayRefundId,
        BigDecimal paymentAmount, BigDecimal refundAmount,
        String refundFailureReason,
        LocalDateTime bookingCreatedAt, LocalDateTime paymentUpdatedAt
) {}
