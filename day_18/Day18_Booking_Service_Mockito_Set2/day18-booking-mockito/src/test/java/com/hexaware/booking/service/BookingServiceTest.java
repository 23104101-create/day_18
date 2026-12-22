package com.hexaware.booking.service;

import com.hexaware.booking.dao.BookingDao;
import com.hexaware.booking.exception.InvalidBookingException;
import com.hexaware.booking.exception.PaymentFailedException;
import com.hexaware.booking.model.Booking;
import com.hexaware.booking.payment.PaymentGateway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Booking Service Mockito Test Suite")
class BookingServiceTest {
    @Mock BookingDao bookingDao;
    @Mock PaymentGateway paymentGateway;
    @InjectMocks BookingService bookingService;
    private Booking validBooking;

    @BeforeEach
    void setUp() { validBooking = new Booking("BK101", "Naveen", 2, 1500.0); }

    @AfterEach
    void tearDown() { validBooking = null; }

    @Test @Tag("smoke") @DisplayName("Create booking when payment succeeds")
    void createBookingSuccess() {
        when(paymentGateway.charge("BK101", 1500.0)).thenReturn(true);
        when(bookingDao.save(validBooking)).thenReturn(validBooking);
        Booking result = bookingService.createBooking(validBooking);
        assertAll(() -> assertNotNull(result), () -> assertEquals("BK101", result.getBookingId()),
                () -> assertEquals("Naveen", result.getCustomerName()));
        verify(paymentGateway, times(1)).charge("BK101", 1500.0);
        verify(bookingDao).save(validBooking);
    }

    @Test @Tag("regression") @DisplayName("Do not save when payment is declined")
    void paymentDeclined() {
        when(paymentGateway.charge("BK101", 1500.0)).thenReturn(false);
        assertThrows(PaymentFailedException.class, () -> bookingService.createBooking(validBooking));
        verify(bookingDao, never()).save(any());
    }

    @Test @DisplayName("Propagate database failure after successful payment")
    void databaseFailure() {
        when(paymentGateway.charge("BK101", 1500.0)).thenReturn(true);
        when(bookingDao.save(validBooking)).thenThrow(new RuntimeException("Database unavailable"));
        RuntimeException ex = assertThrows(RuntimeException.class, () -> bookingService.createBooking(validBooking));
        assertEquals("Database unavailable", ex.getMessage());
        verify(bookingDao, times(1)).save(validBooking);
    }

    @Test @DisplayName("Capture the booking passed to DAO")
    void capturesSavedBooking() {
        when(paymentGateway.charge(anyString(), anyDouble())).thenReturn(true);
        when(bookingDao.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));
        bookingService.createBooking(validBooking);
        ArgumentCaptor<Booking> captor = ArgumentCaptor.forClass(Booking.class);
        verify(bookingDao).save(captor.capture());
        assertEquals("BK101", captor.getValue().getBookingId());
    }

    @Test @DisplayName("Find booking returns present Optional")
    void findBookingPresent() {
        when(bookingDao.findById("BK101")).thenReturn(Optional.of(validBooking));
        assertTrue(bookingService.findBooking("BK101").isPresent());
    }

    @Test @DisplayName("Find booking returns empty Optional")
    void findBookingMissing() {
        when(bookingDao.findById("missing")).thenReturn(Optional.empty());
        assertTrue(bookingService.findBooking("missing").isEmpty());
    }

    @Test @DisplayName("Reject blank booking ID when searching")
    void findBookingInvalidId() {
        assertThrows(InvalidBookingException.class, () -> bookingService.findBooking(" "));
        verifyNoInteractions(bookingDao);
    }

    @Test @DisplayName("Return all bookings")
    void returnsAllBookings() {
        when(bookingDao.findAll()).thenReturn(List.of(validBooking));
        assertEquals(1, bookingService.getAllBookings().size());
    }

    @Test @DisplayName("Stream only bookings above the requested amount")
    void streamFiltersBookings() {
        Booking expensive = new Booking("BK102", "Asha", 1, 3000.0);
        when(bookingDao.findAll()).thenReturn(List.of(validBooking, expensive));
        List<Booking> result = bookingService.findBookingsAboveAmount(2000).toList();
        assertEquals(1, result.size());
        assertEquals("BK102", result.get(0).getBookingId());
    }

    @ParameterizedTest(name = "requested={0}, available={1} => {2}")
    @CsvSource({"1, 1, true", "2, 5, true", "5, 2, false", "10, 0, false"})
    @DisplayName("Check seat availability for valid seat counts")
    void seatAvailability(int requested, int available, boolean expected) {
        assertEquals(expected, bookingService.areSeatsAvailable(requested, available));
    }

    @ParameterizedTest @ValueSource(ints = {0, -1, -5})
    @DisplayName("Reject zero or negative requested seats")
    void rejectInvalidRequestedSeats(int requested) {
        assertThrows(InvalidBookingException.class, () -> bookingService.areSeatsAvailable(requested, 5));
    }

    @Test @DisplayName("Reject negative available seat count")
    void rejectNegativeAvailableSeats() {
        assertThrows(InvalidBookingException.class, () -> bookingService.areSeatsAvailable(1, -1));
    }

    @Test @DisplayName("Reject null booking")
    void rejectNullBooking() {
        assertThrows(InvalidBookingException.class, () -> bookingService.createBooking(null));
        verifyNoInteractions(paymentGateway, bookingDao);
    }

    @Test @DisplayName("Reject zero booking amount")
    void rejectZeroAmount() {
        Booking invalid = new Booking("BK103", "Naveen", 1, 0);
        assertThrows(InvalidBookingException.class, () -> bookingService.createBooking(invalid));
        verifyNoInteractions(paymentGateway, bookingDao);
    }

    @Test @DisplayName("Reject blank booking ID")
    void rejectBlankBookingId() {
        Booking invalid = new Booking(" ", "Naveen", 1, 100);
        assertThrows(InvalidBookingException.class, () -> bookingService.createBooking(invalid));
        verifyNoInteractions(paymentGateway, bookingDao);
    }

    @Test @DisplayName("Reject blank customer name")
    void rejectBlankCustomerName() {
        Booking invalid = new Booking("BK104", " ", 1, 100);
        assertThrows(InvalidBookingException.class, () -> bookingService.createBooking(invalid));
        verifyNoInteractions(paymentGateway, bookingDao);
    }

    @Test @DisplayName("Reject negative seat count")
    void rejectNegativeSeats() {
        Booking invalid = new Booking("BK105", "Naveen", -1, 100);
        assertThrows(InvalidBookingException.class, () -> bookingService.createBooking(invalid));
        verifyNoInteractions(paymentGateway, bookingDao);
    }

    @Test @DisplayName("Reject negative booking amount")
    void rejectNegativeAmount() {
        Booking invalid = new Booking("BK106", "Naveen", 1, -10);
        assertThrows(InvalidBookingException.class, () -> bookingService.createBooking(invalid));
        verifyNoInteractions(paymentGateway, bookingDao);
    }

    @Test @Disabled("Demonstration: enable after adding a real duplicate-booking rule to the service")
    @DisplayName("Disabled duplicate booking test until duplicate rule is implemented")
    void duplicateBookingRulePending() { }
}
