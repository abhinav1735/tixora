package com.tixora.dto.admin;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DashboardStatsResponse(
        long totalBookings,
        long confirmedBookings,
        long pendingBookings,
        long cancelledBookings,
        long expiredBookings,
        long paymentFailedBookings,
        long totalCustomers,
        long totalMovies,
        long totalShows,
        long activeShows,
        long totalTheatres,
        long totalScreens,
        long capturedPayments,
        long refundPendingPayments,
        long refundFailedPayments,
        long refundedPayments,
        BigDecimal grossCapturedAmount,
        BigDecimal totalRefundedAmount,
        BigDecimal netRevenue,
        BigDecimal pendingRefundAmount,
        LocalDateTime generatedAt
) {
}
