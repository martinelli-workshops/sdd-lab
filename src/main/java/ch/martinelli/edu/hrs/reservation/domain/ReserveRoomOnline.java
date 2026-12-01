package ch.martinelli.edu.hrs.reservation.domain;

import ch.martinelli.edu.hrs.roomtype.domain.SearchAvailableRoomTypes;

/**
 * The guest's online reservation of a room type for the stay of a search.
 */
public record ReserveRoomOnline(long roomTypeId, SearchAvailableRoomTypes stay, GuestData guest) {
}
