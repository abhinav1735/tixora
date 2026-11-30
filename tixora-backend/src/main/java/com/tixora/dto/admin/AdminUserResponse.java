package com.tixora.dto.admin;

import java.time.LocalDateTime;

public record AdminUserResponse(
        Long id,
        String fullName,
        String email,
        boolean enabled,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Long totalBookings
) {}
