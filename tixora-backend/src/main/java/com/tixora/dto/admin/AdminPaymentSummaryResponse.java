package com.tixora.dto.admin;

import java.math.BigDecimal;
import java.util.Map;

public record AdminPaymentSummaryResponse(
        Map<String, Long> paymentCounts,
        BigDecimal capturedAmount,
        BigDecimal refundedAmount,
        BigDecimal pendingRefundAmount,
        BigDecimal failedRefundAmount
) {}
