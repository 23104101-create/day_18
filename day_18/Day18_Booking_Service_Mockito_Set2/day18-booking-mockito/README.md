# Day 18 – Booking Service with Mockito (Set 2)

## Requirements
- JDK 17 or later
- Maven 3.8+

## Run tests
```bash
mvn clean test
```

## Generate JaCoCo coverage report
```bash
mvn clean verify
```
Open `target/site/jacoco/index.html` in a browser. The build checks that the `com.hexaware.booking.service` package has at least 90% line coverage. If it fails, inspect the report and add tests for uncovered branches/lines.

## Project structure
- `model/Booking.java` – booking data model
- `dao/BookingDao.java` – persistence interface (mocked in tests)
- `payment/PaymentGateway.java` – payment interface (mocked in tests)
- `service/BookingService.java` – business logic
- `exception/` – validation and payment exceptions
- `BookingServiceTest.java` – JUnit 5 + Mockito tests

## Test coverage in this assignment
Success, payment declined, DAO exception, captured DAO argument, Optional present/empty, stream filtering, seat availability parameterized tests, invalid inputs, and a documented disabled test.

## Important note
The DAO and payment gateway are mocked; no database or real payment provider is contacted. In this simplified example, if payment succeeds and saving to the database then fails, the exception is propagated. A production system should use a transaction/outbox or payment-compensation design to handle that distributed failure safely.
