package com.tixora.dto;

import com.tixora.entity.BookingStatus;
import com.tixora.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CancellationResponse(
        String bookingReference,
        BookingStatus bookingStatus,
        BigDecimal totalBookingAmount,
        BigDecimal cancellationChargePercentage,
        BigDecimal cancellationChargeAmount,
        BigDecimal refundAmount,
        PaymentStatus paymentStatus,
        LocalDateTime cancelledAt,
        String message
) {}
