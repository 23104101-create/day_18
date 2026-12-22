package com.hexaware.booking.payment;

public interface PaymentGateway {
    boolean charge(String bookingId, double amount);
}
