package com.hexaware.booking.service;

import com.hexaware.booking.dao.BookingDao;
import com.hexaware.booking.exception.InvalidBookingException;
import com.hexaware.booking.exception.PaymentFailedException;
import com.hexaware.booking.model.Booking;
import com.hexaware.booking.payment.PaymentGateway;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class BookingService {
    private final BookingDao bookingDao;
    private final PaymentGateway paymentGateway;

    public BookingService(BookingDao bookingDao, PaymentGateway paymentGateway) {
        this.bookingDao = bookingDao;
        this.paymentGateway = paymentGateway;
    }

    public Booking createBooking(Booking booking) {
        if (booking == null) throw new InvalidBookingException("Booking cannot be null");
        if (booking.getBookingId() == null || booking.getBookingId().isBlank())
            throw new InvalidBookingException("Booking ID is required");
        if (booking.getCustomerName() == null || booking.getCustomerName().isBlank())
            throw new InvalidBookingException("Customer name is required");
        if (booking.getSeats() <= 0) throw new InvalidBookingException("At least one seat is required");
        if (booking.getAmount() <= 0) throw new InvalidBookingException("Amount must be greater than zero");

        if (!paymentGateway.charge(booking.getBookingId(), booking.getAmount()))
            throw new PaymentFailedException("Payment declined for booking " + booking.getBookingId());
        return bookingDao.save(booking);
    }

    public Optional<Booking> findBooking(String bookingId) {
        if (bookingId == null || bookingId.isBlank()) throw new InvalidBookingException("Booking ID is required");
        return bookingDao.findById(bookingId);
    }

    public List<Booking> getAllBookings() { return bookingDao.findAll(); }

    public Stream<Booking> findBookingsAboveAmount(double minimumAmount) {
        return bookingDao.findAll().stream().filter(b -> b.getAmount() > minimumAmount);
    }

    public boolean areSeatsAvailable(int requestedSeats, int availableSeats) {
        if (requestedSeats <= 0 || availableSeats < 0)
            throw new InvalidBookingException("Requested seats must be positive and available seats cannot be negative");
        return requestedSeats <= availableSeats;
    }
}
