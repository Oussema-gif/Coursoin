package com.coursoin.hms.user.dto;

import com.coursoin.hms.user.domain.UserAccountStatus;
import com.coursoin.hms.user.domain.UserRole;

import java.time.Instant;

public record UserAccountResponse(
        Long id,
        String username,
        String displayName,
        String email,
        UserRole role,
        UserAccountStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
