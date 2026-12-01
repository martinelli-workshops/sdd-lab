package ch.martinelli.edu.hrs.reservation.domain;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import static ch.martinelli.edu.hrs.db.Sequences.RESERVATION_NUMBER_SEQ;
import static ch.martinelli.edu.hrs.db.tables.Reservation.RESERVATION;

@Repository
public class ReservationRepository {

    private final DSLContext ctx;

    public ReservationRepository(DSLContext ctx) {
        this.ctx = ctx;
    }

    /**
     * Returns the next value of the reservation number sequence; a value is never returned twice.
     */
    public long nextReservationNumber() {
        // UC-002 BR-003: Reservation numbers come from a sequence and are never reused.
        return ctx.nextval(RESERVATION_NUMBER_SEQ);
    }

    /**
     * Inserts the reservation and returns the new id.
     */
    public long insert(NewReservation reservation) {
        return ctx.insertInto(RESERVATION)
            .set(RESERVATION.RESERVATION_NUMBER, reservation.reservationNumber())
            .set(RESERVATION.GUEST_ID, reservation.guestId())
            .set(RESERVATION.ROOM_TYPE_ID, reservation.roomTypeId())
            .set(RESERVATION.ARRIVAL_DATE, reservation.arrivalDate())
            .set(RESERVATION.DEPARTURE_DATE, reservation.departureDate())
            .set(RESERVATION.NUMBER_OF_PERSONS, reservation.numberOfPersons())
            .set(RESERVATION.NIGHTLY_PRICE, reservation.nightlyPrice())
            .set(RESERVATION.TOTAL_PRICE, reservation.totalPrice())
            .set(RESERVATION.STATUS, reservation.status().name())
            .set(RESERVATION.CREATED_AT, reservation.createdAt())
            .returning(RESERVATION.ID)
            .fetchSingle(RESERVATION.ID);
    }

}
