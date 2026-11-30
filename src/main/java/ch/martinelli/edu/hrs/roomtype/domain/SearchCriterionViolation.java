package ch.martinelli.edu.hrs.roomtype.domain;

/**
 * A search criterion that is missing or breaks a business rule, with the message for the guest.
 */
public record SearchCriterionViolation(SearchCriterion criterion, String message) {
}
