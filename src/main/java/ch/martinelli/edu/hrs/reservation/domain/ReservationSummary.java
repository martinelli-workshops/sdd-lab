package ch.martinelli.edu.hrs.reservation.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * The summary the guest confirms (UC-002 step 6).
 */
public record ReservationSummary(String roomTypeName, LocalDate arrivalDate, LocalDate departureDate,
        int numberOfPersons, BigDecimal nightlyPrice, BigDecimal totalPrice) {
}
