package com.gotogether.backend.repository;

import com.gotogether.backend.entity.PassengerLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PassengerLocationRepository
        extends JpaRepository<PassengerLocation, Long> {

    Optional<PassengerLocation> findByBooking_Id(Long bookingId);

    List<PassengerLocation> findByBooking_Ride_Id(Long rideId);

    void deleteByBooking_Id(Long bookingId);
}
