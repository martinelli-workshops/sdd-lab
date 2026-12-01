package ch.martinelli.edu.hrs.roomtype.domain;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Room types and their availability.
 */
@Service
@Transactional(readOnly = true)
public class RoomTypeService {

    static final int RESERVATION_WINDOW_DAYS = 365;

    static final int MAX_NIGHTS = 30;

    private final RoomTypeRepository repository;

    private final Clock clock;

    public RoomTypeService(RoomTypeRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /**
     * UC-001 steps 4–6: returns the available room types with their nightly and total price,
     * ordered by nightly price and name.
     * @throws InvalidSearchCriteriaException A1, with one violation per criterion
     * @throws NoRoomTypeAccommodatesException A2
     * @throws NoRoomTypeAvailableException A3
     */
    public List<RoomTypeOffer> searchAvailable(SearchAvailableRoomTypes criteria) {
        List<SearchCriterionViolation> violations = validate(criteria);
        if (!violations.isEmpty()) {
            throw new InvalidSearchCriteriaException(violations);
        }
        int numberOfPersons = criteria.numberOfPersons();

        // UC-001 BR-004: A room type accommodates persons up to its capacity.
        Optional<Integer> largestCapacity = repository.findMaxActiveCapacity();
        if (largestCapacity.isPresent() && numberOfPersons > largestCapacity.get()) {
            throw new NoRoomTypeAccommodatesException(numberOfPersons, largestCapacity.get());
        }

        List<AvailableRoomType> available = repository.findAvailable(criteria.arrivalDate(),
                criteria.departureDate(), numberOfPersons);
        if (available.isEmpty()) {
            throw new NoRoomTypeAvailableException();
        }

        long nights = ChronoUnit.DAYS.between(criteria.arrivalDate(), criteria.departureDate());
        return available.stream()
            .map(roomType -> new RoomTypeOffer(roomType.id(), roomType.name(), roomType.capacity(),
                    roomType.nightlyPrice(), totalPrice(roomType.nightlyPrice(), nights)))
            .toList();
    }

    /**
     * UC-002 step 6: returns the room type's offer with its current nightly price and the total
     * price of the stay, without an offer when the room type is no longer active or does not
     * accommodate the persons.
     * @throws InvalidSearchCriteriaException when the stay breaks a rule of UC-001
     */
    public Availability findOffer(long roomTypeId, SearchAvailableRoomTypes stay) {
        requireValid(stay);
        Optional<RoomTypeOffer> offer = repository.findActiveById(roomTypeId)
            // UC-001 BR-004: A room type accommodates persons up to its capacity.
            .filter(roomType -> roomType.capacity() >= stay.numberOfPersons())
            .map(roomType -> new RoomTypeOffer(roomType.id(), roomType.name(), roomType.capacity(),
                    roomType.nightlyPrice(), totalPrice(roomType.nightlyPrice(), nights(stay))));
        String name = offer.map(RoomTypeOffer::name)
            .orElseGet(() -> repository.findNameById(roomTypeId).orElse(""));
        return new Availability(name, offer);
    }

    /**
     * UC-002 step 8: locks the room type until the end of the caller's transaction and returns
     * its offer with the current nightly price when it still has a free room for every night of
     * the stay; otherwise the name of the room type that is no longer available (A3).
     * @throws InvalidSearchCriteriaException when the stay breaks a rule of UC-001
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Availability lockAvailability(long roomTypeId, SearchAvailableRoomTypes stay) {
        requireValid(stay);
        // UC-002 BR-005: Of two guests confirming the last free room, only one gets it.
        String name = repository.lockForReservation(roomTypeId).orElse("");
        // UC-002 BR-005: Stored only with a free room every night (UC-001 BR-005).
        Optional<RoomTypeOffer> offer = repository
            .findAvailable(stay.arrivalDate(), stay.departureDate(), stay.numberOfPersons())
            .stream()
            .filter(roomType -> roomType.id() == roomTypeId)
            .findFirst()
            .map(roomType -> new RoomTypeOffer(roomType.id(), roomType.name(), roomType.capacity(),
                    roomType.nightlyPrice(), totalPrice(roomType.nightlyPrice(), nights(stay))));
        return new Availability(name, offer);
    }

    /**
     * The room type's name, and its offer when it is still offered for the stay.
     */
    public record Availability(String roomTypeName, Optional<RoomTypeOffer> offer) {
    }

    private void requireValid(SearchAvailableRoomTypes stay) {
        List<SearchCriterionViolation> violations = validate(stay);
        if (!violations.isEmpty()) {
            throw new InvalidSearchCriteriaException(violations);
        }
    }

    private static long nights(SearchAvailableRoomTypes stay) {
        return ChronoUnit.DAYS.between(stay.arrivalDate(), stay.departureDate());
    }

    // UC-001 BR-006: Total price = number of nights × current nightly price.
    private static BigDecimal totalPrice(BigDecimal nightlyPrice, long nights) {
        return nightlyPrice.multiply(BigDecimal.valueOf(nights));
    }

    /**
     * UC-001 step 4, A1: checks every search criterion and returns one violation for each that is
     * missing or breaks a rule.
     */
    private List<SearchCriterionViolation> validate(SearchAvailableRoomTypes criteria) {
        List<SearchCriterionViolation> violations = new ArrayList<>();
        LocalDate arrival = criteria.arrivalDate();
        LocalDate departure = criteria.departureDate();
        Integer persons = criteria.numberOfPersons();

        if (arrival == null) {
            violations.add(new SearchCriterionViolation(SearchCriterion.ARRIVAL_DATE,
                    "Arrival date is required."));
        }
        else {
            // UC-001 BR-002: Arrival is today or later and at most 365 days after today.
            LocalDate today = LocalDate.now(clock);
            if (arrival.isBefore(today) || arrival.isAfter(today.plusDays(RESERVATION_WINDOW_DAYS))) {
                violations.add(new SearchCriterionViolation(SearchCriterion.ARRIVAL_DATE,
                        "Arrival date must be between today and 365 days from today (BR-002)."));
            }
        }

        if (departure == null) {
            violations.add(new SearchCriterionViolation(SearchCriterion.DEPARTURE_DATE,
                    "Departure date is required."));
        }
        else if (arrival != null) {
            // UC-001 BR-001: The departure date must be after the arrival date.
            if (!departure.isAfter(arrival)) {
                violations.add(new SearchCriterionViolation(SearchCriterion.DEPARTURE_DATE,
                        "Departure date must be after the arrival date (BR-001)."));
            }
            // UC-001 BR-003: A stay searched online has at most 30 nights.
            else if (ChronoUnit.DAYS.between(arrival, departure) > MAX_NIGHTS) {
                violations.add(new SearchCriterionViolation(SearchCriterion.DEPARTURE_DATE,
                        "A stay can have at most 30 nights; longer stays are reserved at the reception (BR-003)."));
            }
        }

        if (persons == null) {
            violations.add(new SearchCriterionViolation(SearchCriterion.NUMBER_OF_PERSONS,
                    "Number of persons is required."));
        }
        // UC-001 BR-004: The number of persons is at least one.
        else if (persons < 1) {
            violations.add(new SearchCriterionViolation(SearchCriterion.NUMBER_OF_PERSONS,
                    "Number of persons must be at least 1 (BR-004)."));
        }
        return violations;
    }

}
