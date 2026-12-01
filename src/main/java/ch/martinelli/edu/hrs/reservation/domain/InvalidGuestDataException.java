package ch.martinelli.edu.hrs.reservation.domain;

import ch.martinelli.edu.hrs.core.domain.BusinessRuleException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * UC-002 A1: the first name, the last name, or the email address is missing or not valid.
 */
public class InvalidGuestDataException extends BusinessRuleException {

    private final transient List<GuestDataViolation> violations;

    public InvalidGuestDataException(List<GuestDataViolation> violations) {
        super(violations.stream().map(GuestDataViolation::message).collect(Collectors.joining(" ")));
        this.violations = List.copyOf(violations);
    }

    public List<GuestDataViolation> getViolations() {
        return violations;
    }

}
