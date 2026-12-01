package ch.martinelli.edu.hrs.reservation.domain;

import ch.martinelli.edu.hrs.guest.domain.GuestService;
import ch.martinelli.edu.hrs.roomtype.domain.InvalidSearchCriteriaException;
import ch.martinelli.edu.hrs.roomtype.domain.RoomTypeOffer;
import ch.martinelli.edu.hrs.roomtype.domain.RoomTypeService;
import ch.martinelli.edu.hrs.roomtype.domain.RoomTypeService.Availability;
import ch.martinelli.edu.hrs.roomtype.domain.SearchAvailableRoomTypes;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Reservations of room types.
 */
@Service
@Transactional(readOnly = true)
public class ReservationService {

    static final int MAX_NAME_LENGTH = 100;

    static final int MAX_EMAIL_LENGTH = 255;

    /** The email format of the guest table's check constraint. */
    static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final ReservationRepository repository;

    private final RoomTypeService roomTypeService;

    private final GuestService guestService;

    private final Clock clock;

    public ReservationService(ReservationRepository repository, RoomTypeService roomTypeService,
            GuestService guestService, Clock clock) {
        this.repository = repository;
        this.roomTypeService = roomTypeService;
        this.guestService = guestService;
        this.clock = clock;
    }

    /**
     * UC-002 steps 5–6: checks the guest data and returns the summary of the reservation with the
     * current nightly price and the total price.
     * @throws InvalidGuestDataException A1, with one violation per entry
     * @throws RoomTypeNoLongerAvailableException A3, when the room type is no longer offered
     * @throws InvalidSearchCriteriaException when the stay breaks a rule of UC-001
     */
    public ReservationSummary summarize(ReserveRoomOnline reservation) {
        requireValid(reservation.guest());
        SearchAvailableRoomTypes stay = reservation.stay();
        Availability availability = roomTypeService.findOffer(reservation.roomTypeId(), stay);
        RoomTypeOffer offer = availability.offer()
            .orElseThrow(() -> new RoomTypeNoLongerAvailableException(availability.roomTypeName()));
        // UC-002 BR-004: Total price = number of nights × nightly price.
        return new ReservationSummary(offer.name(), stay.arrivalDate(), stay.departureDate(),
                stay.numberOfPersons(), offer.nightlyPrice(), offer.totalPrice());
    }

    /**
     * UC-002 steps 8–10: stores the reservation with status Reserved for the guest and returns
     * the confirmation; A3 when the room type has no free room left for a night of the stay.
     * @throws InvalidGuestDataException A1, with one violation per entry
     * @throws RoomTypeNoLongerAvailableException A3
     * @throws InvalidSearchCriteriaException when the stay breaks a rule of UC-001
     */
    @Transactional
    public ReservationConfirmation reserve(ReserveRoomOnline reservation) {
        GuestData guest = requireValid(reservation.guest());
        SearchAvailableRoomTypes stay = reservation.stay();

        // UC-002 BR-005: Stored only when the room type has a free room every night.
        Availability availability = roomTypeService.lockAvailability(reservation.roomTypeId(), stay);
        RoomTypeOffer offer = availability.offer()
            .orElseThrow(() -> new RoomTypeNoLongerAvailableException(availability.roomTypeName()));

        // UC-002 BR-002: The email identifies the guest; names are replaced.
        long guestId = guestService.record(guest.firstName(), guest.lastName(), guest.email());

        // UC-002 BR-003: Reservation number from a sequence, zero-padded to seven digits.
        String reservationNumber = "%07d".formatted(repository.nextReservationNumber());

        // UC-002 BR-004: Keeps nightly price at confirmation; total = nights × it.
        repository.insert(new NewReservation(reservationNumber, guestId, offer.id(), stay.arrivalDate(),
                stay.departureDate(), stay.numberOfPersons(), offer.nightlyPrice(), offer.totalPrice(),
                ReservationStatus.RESERVED, LocalDateTime.now(clock)));

        // UC-002 BR-006: The confirmation is shown on screen only; no email is sent.
        return new ReservationConfirmation(reservationNumber, offer.name(), stay.arrivalDate(),
                stay.departureDate(), stay.numberOfPersons(), offer.totalPrice());
    }

    private static GuestData requireValid(GuestData guest) {
        List<GuestDataViolation> violations = validate(guest);
        if (!violations.isEmpty()) {
            throw new InvalidGuestDataException(violations);
        }
        return guest;
    }

    /**
     * UC-002 step 5, A1: checks every entry of the guest data and returns one violation for each
     * that is missing or breaks BR-001.
     */
    // UC-002 BR-001: Names required, at most 100 chars; email required, max 255, valid.
    private static List<GuestDataViolation> validate(GuestData guest) {
        List<GuestDataViolation> violations = new ArrayList<>();
        checkName(violations, GuestDataEntry.FIRST_NAME, "First name", guest.firstName());
        checkName(violations, GuestDataEntry.LAST_NAME, "Last name", guest.lastName());

        String email = guest.email();
        if (isMissing(email)) {
            violations.add(new GuestDataViolation(GuestDataEntry.EMAIL, "Email address is required."));
        }
        else if (email.length() > MAX_EMAIL_LENGTH) {
            violations.add(new GuestDataViolation(GuestDataEntry.EMAIL,
                    "Email address can have at most 255 characters (BR-001)."));
        }
        else if (!EMAIL_PATTERN.matcher(email).matches()) {
            violations.add(new GuestDataViolation(GuestDataEntry.EMAIL,
                    "Email address must be a valid email address (BR-001)."));
        }
        return violations;
    }

    private static void checkName(List<GuestDataViolation> violations, GuestDataEntry entry, String label,
            String name) {
        if (isMissing(name)) {
            violations.add(new GuestDataViolation(entry, label + " is required."));
        }
        else if (name.length() > MAX_NAME_LENGTH) {
            violations.add(new GuestDataViolation(entry,
                    label + " can have at most 100 characters (BR-001)."));
        }
    }

    private static boolean isMissing(String value) {
        return value == null || value.isBlank();
    }

}
