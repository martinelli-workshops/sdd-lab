package ch.martinelli.edu.hrs.roomtype.domain;

import java.math.BigDecimal;

/**
 * An active room type that accommodates the number of persons and has a free room for every
 * night of a stay.
 */
public record AvailableRoomType(long id, String name, int capacity, BigDecimal nightlyPrice) {
}
