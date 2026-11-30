package ch.martinelli.edu.hrs.roomtype.domain;

import ch.martinelli.edu.hrs.core.domain.BusinessRuleException;

/**
 * UC-001 A2: the number of persons exceeds the capacity of every active room type.
 */
public class NoRoomTypeAccommodatesException extends BusinessRuleException {

    public NoRoomTypeAccommodatesException(int numberOfPersons, int largestCapacity) {
        super("No room type accommodates " + numberOfPersons + " persons. The largest room type accommodates "
                + largestCapacity + " persons.");
    }

}
