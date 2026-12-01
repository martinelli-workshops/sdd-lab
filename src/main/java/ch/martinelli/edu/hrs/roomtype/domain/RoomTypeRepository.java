package ch.martinelli.edu.hrs.roomtype.domain;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Records;
import org.jooq.Row1;
import org.jooq.Table;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static ch.martinelli.edu.hrs.db.tables.Reservation.RESERVATION;
import static ch.martinelli.edu.hrs.db.tables.Room.ROOM;
import static ch.martinelli.edu.hrs.db.tables.RoomType.ROOM_TYPE;
import static org.jooq.impl.DSL.count;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.max;
import static org.jooq.impl.DSL.notExists;
import static org.jooq.impl.DSL.select;
import static org.jooq.impl.DSL.selectOne;

@Repository
public class RoomTypeRepository {

    private static final String STATUS_RESERVED = "RESERVED";

    private static final String STATUS_CHECKED_IN = "CHECKED_IN";

    private final DSLContext ctx;

    public RoomTypeRepository(DSLContext ctx) {
        this.ctx = ctx;
    }

    /**
     * Returns the largest capacity of the active room types, or empty when there is none.
     */
    public Optional<Integer> findMaxActiveCapacity() {
        return Optional.ofNullable(ctx.select(max(ROOM_TYPE.CAPACITY))
            .from(ROOM_TYPE)
            // UC-001 BR-004: Only active room types are offered.
            .where(ROOM_TYPE.ACTIVE.isTrue())
            .fetchOne(0, Integer.class));
    }

    /**
     * Returns the active room type with the id, or empty when there is none.
     */
    public Optional<RoomTypeDetail> findActiveById(long id) {
        return ctx.select(ROOM_TYPE.ID, ROOM_TYPE.NAME, ROOM_TYPE.CAPACITY, ROOM_TYPE.NIGHTLY_PRICE)
            .from(ROOM_TYPE)
            .where(ROOM_TYPE.ID.eq(id))
            // UC-001 BR-004: Only active room types are offered.
            .and(ROOM_TYPE.ACTIVE.isTrue())
            .fetchOptional(Records.mapping(RoomTypeDetail::new));
    }

    /**
     * Returns the name of the room type with the id, active or not, or empty when there is none.
     */
    public Optional<String> findNameById(long id) {
        return ctx.select(ROOM_TYPE.NAME)
            .from(ROOM_TYPE)
            .where(ROOM_TYPE.ID.eq(id))
            .fetchOptional(ROOM_TYPE.NAME);
    }

    /**
     * Locks the room type's row until the end of the transaction, so that concurrent reservations
     * of the same room type check and store one after the other; returns its name, or empty when
     * the room type does not exist.
     */
    public Optional<String> lockForReservation(long id) {
        // UC-002 BR-005: Of two guests confirming the last free room, only one gets it.
        return ctx.select(ROOM_TYPE.NAME)
            .from(ROOM_TYPE)
            .where(ROOM_TYPE.ID.eq(id))
            .forUpdate()
            .fetchOptional(ROOM_TYPE.NAME);
    }

    /**
     * Returns the active room types that accommodate the number of persons and have a free room
     * for every night from the arrival date up to the night before the departure date.
     */
    public List<AvailableRoomType> findAvailable(LocalDate arrivalDate, LocalDate departureDate,
            int numberOfPersons) {
        List<LocalDate> nights = arrivalDate.datesUntil(departureDate).toList();
        if (nights.isEmpty()) {
            return List.of();
        }
        @SuppressWarnings("unchecked")
        Row1<LocalDate>[] rows = nights.stream().map(DSL::row).toArray(Row1[]::new);
        Table<?> nightTable = DSL.values(rows).as("nights", "night");
        Field<LocalDate> night = nightTable.field("night", LocalDate.class);

        Field<Integer> reservationsOfNight = field(select(count())
            .from(RESERVATION)
            .where(RESERVATION.ROOM_TYPE_ID.eq(ROOM_TYPE.ID))
            .and(RESERVATION.STATUS.in(STATUS_RESERVED, STATUS_CHECKED_IN))
            .and(RESERVATION.ARRIVAL_DATE.le(night))
            .and(RESERVATION.DEPARTURE_DATE.gt(night)));

        // UC-001 BR-005: Rooms with room status Out of Service count as active rooms.
        Field<Integer> activeRooms = field(select(count())
            .from(ROOM)
            .where(ROOM.ROOM_TYPE_ID.eq(ROOM_TYPE.ID))
            .and(ROOM.ACTIVE.isTrue()));

        return ctx.select(ROOM_TYPE.ID, ROOM_TYPE.NAME, ROOM_TYPE.CAPACITY, ROOM_TYPE.NIGHTLY_PRICE)
            .from(ROOM_TYPE)
            // UC-001 BR-004: Only active room types are offered.
            .where(ROOM_TYPE.ACTIVE.isTrue())
            // UC-001 BR-004: The capacity is equal to or greater than the number of persons.
            .and(ROOM_TYPE.CAPACITY.ge(numberOfPersons))
            // UC-001 BR-005: Reserved or Checked In reservations < active rooms, every night.
            .and(notExists(selectOne().from(nightTable).where(reservationsOfNight.ge(activeRooms))))
            // UC-001 BR-007: By nightly price, lowest first, then by name.
            .orderBy(ROOM_TYPE.NIGHTLY_PRICE.asc(), ROOM_TYPE.NAME.asc())
            .fetch(Records.mapping(AvailableRoomType::new));
    }

}
