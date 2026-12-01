package ch.martinelli.edu.hrs.reservation.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A reservation to store, before it has an id.
 */
public record NewReservation(String reservationNumber, long guestId, long roomTypeId, LocalDate arrivalDate,
        LocalDate departureDate, int numberOfPersons, BigDecimal nightlyPrice, BigDecimal totalPrice,
        ReservationStatus status, LocalDateTime createdAt) {
}
