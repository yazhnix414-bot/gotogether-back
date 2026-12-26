package com.gotogether.backend.dto;

import java.time.LocalDateTime;

public record PassengerLocationResponse(
    Long bookingId,
    Long passengerId,
    String passengerName,
    String passengerPhotoUrl,
    String bookingStatus,
    Double latitude,
    Double longitude,
    Double accuracyMeters,
    LocalDateTime updatedAt
) {}
