package com.hexaware.booking.dao;

import com.hexaware.booking.model.Booking;
import java.util.List;
import java.util.Optional;

public interface BookingDao {
    Booking save(Booking booking);
    Optional<Booking> findById(String bookingId);
    List<Booking> findAll();
}
