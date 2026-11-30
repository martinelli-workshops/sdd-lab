package ch.martinelli.edu.hrs.roomtype.domain;

import java.math.BigDecimal;

/**
 * An available room type with its nightly price and the total price of the searched stay.
 */
public record RoomTypeOffer(long id, String name, int capacity, BigDecimal nightlyPrice,
        BigDecimal totalPrice) {
}
