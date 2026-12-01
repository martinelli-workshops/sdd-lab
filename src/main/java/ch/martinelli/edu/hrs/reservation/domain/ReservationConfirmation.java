package ch.martinelli.edu.hrs.reservation.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The confirmation of a stored reservation (UC-002 step 10).
 */
public record ReservationConfirmation(String reservationNumber, String roomTypeName, LocalDate arrivalDate,
        LocalDate departureDate, int numberOfPersons, BigDecimal totalPrice) {
}
