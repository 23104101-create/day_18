package com.hexaware.booking.model;

public class Booking {
    private final String bookingId;
    private final String customerName;
    private final int seats;
    private final double amount;

    public Booking(String bookingId, String customerName, int seats, double amount) {
        this.bookingId = bookingId;
        this.customerName = customerName;
        this.seats = seats;
        this.amount = amount;
    }
    public String getBookingId() { return bookingId; }
    public String getCustomerName() { return customerName; }
    public int getSeats() { return seats; }
    public double getAmount() { return amount; }
}
