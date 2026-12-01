package ch.martinelli.edu.hrs.reservation.domain;

import ch.martinelli.edu.hrs.core.domain.BusinessRuleException;

/**
 * UC-002 A3: the selected room type no longer has a free room for every night of the stay.
 */
public class RoomTypeNoLongerAvailableException extends BusinessRuleException {

    public RoomTypeNoLongerAvailableException(String roomTypeName) {
        super("The room type " + roomTypeName + " is no longer available for this stay.");
    }

}
