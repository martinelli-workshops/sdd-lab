package ch.martinelli.edu.hrs.reservation.domain;

/**
 * An entry of the guest data that is missing or breaks a business rule, with the message for the
 * guest.
 */
public record GuestDataViolation(GuestDataEntry entry, String message) {
}
