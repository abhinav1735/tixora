package com.tixora.dto.admin;

import java.util.List;

public record AdminPaymentPageResponse(
        List<AdminPaymentResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {}
