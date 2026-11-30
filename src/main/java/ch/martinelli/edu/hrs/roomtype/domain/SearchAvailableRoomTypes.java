package ch.martinelli.edu.hrs.roomtype.domain;

import java.time.LocalDate;

/**
 * The search criteria the guest enters; any of them may be missing.
 */
public record SearchAvailableRoomTypes(LocalDate arrivalDate, LocalDate departureDate,
        Integer numberOfPersons) {
}
