package com.gotogether.backend.dto;

import java.time.LocalDateTime;

/**
 * token is only filled by PUT /api/users/me when the email changed, because the
 * JWT subject is the email address and the old token stops working after a change.
 */
public record UserProfileResponse(
    Long userId,
    String fullName,
    String mobileNumber,
    String email,
    String role,
    LocalDateTime createdAt,
    String photoUrl,
    String token
) {}
