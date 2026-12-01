package ch.martinelli.edu.hrs.roomtype.domain;

import java.math.BigDecimal;

/**
 * An active room type with its current nightly price.
 */
public record RoomTypeDetail(long id, String name, int capacity, BigDecimal nightlyPrice) {
}
