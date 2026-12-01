package ch.martinelli.edu.hrs.reservation.domain;

/**
 * The first name, last name, and email address the guest enters; any of them may be missing.
 */
public record GuestData(String firstName, String lastName, String email) {
}
