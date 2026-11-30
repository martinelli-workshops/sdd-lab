package ch.martinelli.edu.hrs.roomtype.domain;

import ch.martinelli.edu.hrs.core.domain.BusinessRuleException;

/**
 * UC-001 A3: no room type that accommodates the number of persons has a free room for every
 * night of the stay.
 */
public class NoRoomTypeAvailableException extends BusinessRuleException {

    public NoRoomTypeAvailableException() {
        super("No room type is available for this stay.");
    }

}
