package ch.martinelli.edu.hrs.guest.domain;

import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import static ch.martinelli.edu.hrs.db.tables.Guest.GUEST;

@Repository
public class GuestRepository {

    private final DSLContext ctx;

    public GuestRepository(DSLContext ctx) {
        this.ctx = ctx;
    }

    /**
     * Returns the id of the guest with the email address, compared without regard to upper and
     * lower case, or empty when there is none.
     */
    public Optional<Long> findIdByEmail(String email) {
        return ctx.select(GUEST.ID)
            .from(GUEST)
            // UC-002 BR-002: Email addresses are compared without regard to case.
            .where(GUEST.EMAIL.equalIgnoreCase(email))
            .fetchOptional(GUEST.ID);
    }

    /**
     * Inserts a guest and returns the new id.
     */
    public long insert(String firstName, String lastName, String email) {
        return ctx.insertInto(GUEST)
            .set(GUEST.FIRST_NAME, firstName)
            .set(GUEST.LAST_NAME, lastName)
            .set(GUEST.EMAIL, email)
            .returning(GUEST.ID)
            .fetchSingle(GUEST.ID);
    }

    /**
     * Replaces the first name and the last name of the guest; returns whether the guest exists.
     */
    public boolean updateName(long id, String firstName, String lastName) {
        return ctx.update(GUEST)
            .set(GUEST.FIRST_NAME, firstName)
            .set(GUEST.LAST_NAME, lastName)
            .where(GUEST.ID.eq(id))
            .execute() == 1;
    }

}
