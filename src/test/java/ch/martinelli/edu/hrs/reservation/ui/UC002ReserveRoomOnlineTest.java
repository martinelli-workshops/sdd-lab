package ch.martinelli.edu.hrs.reservation.ui;

import ch.martinelli.edu.hrs.core.ui.HrsBrowserlessTest;
import ch.martinelli.edu.hrs.reservation.domain.GuestData;
import ch.martinelli.edu.hrs.reservation.domain.ReservationService;
import ch.martinelli.edu.hrs.reservation.domain.ReserveRoomOnline;
import ch.martinelli.edu.hrs.reservation.domain.RoomTypeNoLongerAvailableException;
import ch.martinelli.edu.hrs.roomtype.domain.RoomTypeOffer;
import ch.martinelli.edu.hrs.roomtype.domain.SearchAvailableRoomTypes;
import ch.martinelli.edu.hrs.roomtype.ui.SearchAvailableRoomTypesView;
import ch.martinelli.edu.hrs.usecase.UseCase;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasValidation;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.DescriptionList;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-002 Reserve Room Online, tested through the views against the real services and database.
 * Test data: {@code R__uc001_search_available_room_types.sql} (room types) and
 * {@code R__uc002_reserve_room_online.sql} (returning guest).
 */
class UC002ReserveRoomOnlineTest extends HrsBrowserlessTest {

    private static final Instant NOW = Instant.parse("2027-06-01T08:00:00Z");

    private static final ZoneId HOTEL_ZONE = ZoneId.of("Europe/Zurich");

    /** A clock at the hotel that A4 moves past midnight; every test starts at {@link #NOW}. */
    private static final MovableClock HOTEL_CLOCK = new MovableClock(NOW, HOTEL_ZONE);

    @TestBean
    Clock clock;

    static Clock clock() {
        return HOTEL_CLOCK;
    }

    @Autowired
    JdbcClient jdbc;

    @Autowired
    ReservationService reservationService;

    /** Three nights in a period no UC-001 test searches. */
    private static final LocalDate ARRIVAL = LocalDate.of(2028, 2, 1);

    private static final LocalDate DEPARTURE = LocalDate.of(2028, 2, 4);

    private static final long TWIN = 1001;

    private static final String NEW_EMAIL = "lea.schmid@uc002.example.com";

    @AfterEach
    void removeCreatedData() {
        HOTEL_CLOCK.set(NOW);
        jdbc.sql("delete from reservation where arrival_date >= date '2028-01-01'").update();
        jdbc.sql("""
                delete from reservation
                where guest_id in (select id from guest where lower(email) like '%@uc002.example.com')
                """).update();
        jdbc.sql("delete from guest where lower(email) like '%@uc002.example.com'").update();
        jdbc.sql("update guest set first_name = 'Clara', last_name = 'Brunner' where id = 2001").update();
        jdbc.sql("update room_type set nightly_price = 180.00, capacity = 2, active = true where id = :id")
            .param("id", TWIN)
            .update();
    }

    // ---------------------------------------------------------------- Main Success Scenario

    @Test
    @UseCase(id = "UC-002", businessRules = {"BR-002", "BR-003", "BR-004", "BR-006"})
    void guest_reserves_room_type_and_sees_confirmation() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);

        // step 3: the system asks for first name, last name, and email address
        assertThat(firstName().isVisible()).isTrue();
        assertThat(lastName().isVisible()).isTrue();
        assertThat(email().isVisible()).isTrue();

        enterGuestData("Lea", "Schmid", NEW_EMAIL);
        clickContinue();

        // step 6: summary
        assertThat(details("summary")).containsExactly(
                Map.entry("Room Type", "Twin"),
                Map.entry("Arrival Date", "2028-02-01"),
                Map.entry("Departure Date", "2028-02-04"),
                Map.entry("Number of Persons", "2"),
                Map.entry("Nightly Price", "CHF 180.00"),
                Map.entry("Total Price", "CHF 540.00"));
        assertThat(reservationsFrom(ARRIVAL)).isZero();

        clickButton("Confirm Reservation");

        // step 10: confirmation
        assertThat(find(H2.class).withText("Reservation Confirmed").exists()).isTrue();
        Map<String, String> confirmation = details("confirmation");
        String reservationNumber = confirmation.get("Reservation Number");
        assertThat(confirmation).containsExactly(
                Map.entry("Reservation Number", reservationNumber),
                Map.entry("Room Type", "Twin"),
                Map.entry("Arrival Date", "2028-02-01"),
                Map.entry("Departure Date", "2028-02-04"),
                Map.entry("Number of Persons", "2"),
                Map.entry("Total Price", "CHF 540.00"));
        // OQ-018: sequential number, zero-padded to seven digits
        assertThat(reservationNumber).matches("\\d{7}");

        // postconditions, read back from the database
        StoredReservation stored = storedReservation(reservationNumber).orElseThrow();
        assertThat(stored.roomTypeId()).isEqualTo(TWIN);
        assertThat(stored.arrivalDate()).isEqualTo(ARRIVAL);
        assertThat(stored.departureDate()).isEqualTo(DEPARTURE);
        assertThat(stored.numberOfPersons()).isEqualTo(2);
        assertThat(stored.nightlyPrice()).isEqualByComparingTo("180.00");
        assertThat(stored.totalPrice()).isEqualByComparingTo("540.00");
        assertThat(stored.status()).isEqualTo("RESERVED");
        assertThat(stored.createdAt()).isEqualTo(LocalDateTime.of(2027, 6, 1, 10, 0));
        assertThat(stored.guestEmail()).isEqualTo(NEW_EMAIL);
        assertThat(stored.guestFirstName()).isEqualTo("Lea");
        assertThat(stored.guestLastName()).isEqualTo("Schmid");
    }

    // ---------------------------------------------------------------- BR-001 Guest Data

    @Test
    @UseCase(id = "UC-002", businessRules = {"BR-001"})
    void longest_allowed_names_and_email_are_accepted() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        String email = "a".repeat(255 - "@uc002.example.com".length()) + "@uc002.example.com";

        enterGuestData("F".repeat(100), "L".repeat(100), email);
        clickContinue();

        // the guest form is replaced by the summary only when every entry is valid
        assertThat(find(H2.class).withText("Summary").exists()).isTrue();
        assertThat(details("summary")).containsEntry("Room Type", "Twin");
    }

    // ---------------------------------------------------------------- BR-002 Returning Guest

    @Test
    @UseCase(id = "UC-002", businessRules = {"BR-002"})
    void returning_guest_is_recognized_by_email_regardless_of_case_and_gets_the_new_names() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        enterGuestData("Clara Maria", "Brunner-Huber", "Clara.Brunner@Example.COM");
        clickContinue();
        clickButton("Confirm Reservation");

        StoredReservation stored = storedReservation(details("confirmation").get("Reservation Number"))
            .orElseThrow();
        assertThat(stored.guestId()).isEqualTo(2001);
        assertThat(stored.guestFirstName()).isEqualTo("Clara Maria");
        assertThat(stored.guestLastName()).isEqualTo("Brunner-Huber");
        assertThat(jdbc.sql("select count(*) from guest where lower(email) = 'clara.brunner@example.com'")
            .query(Integer.class).single()).isEqualTo(1);
    }

    // ---------------------------------------------------------------- BR-003 Reservation Number

    @Test
    @UseCase(id = "UC-002", businessRules = {"BR-003"})
    void reservation_number_is_not_reused_after_a_cancellation() {
        String first = reserve("Twin", ARRIVAL, DEPARTURE, NEW_EMAIL);
        jdbc.sql("update reservation set status = 'CANCELLED' where reservation_number = :number")
            .param("number", first)
            .update();

        String second = reserve("Twin", ARRIVAL, DEPARTURE, "max.frei@uc002.example.com");

        assertThat(second).isNotEqualTo(first);
        assertThat(jdbc.sql("select count(*) from reservation where reservation_number in (:numbers)")
            .param("numbers", List.of(first, second))
            .query(Integer.class)
            .single()).isEqualTo(2);
    }

    @Test
    @UseCase(id = "UC-002", businessRules = {"BR-003"})
    void reservation_numbers_are_assigned_in_ascending_order() {
        String first = reserve("Twin", ARRIVAL, DEPARTURE, NEW_EMAIL);
        String second = reserve("Double", ARRIVAL, DEPARTURE, "max.frei@uc002.example.com");

        assertThat(first).matches("\\d{7}");
        assertThat(second).matches("\\d{7}");
        assertThat(Long.parseLong(second)).isGreaterThan(Long.parseLong(first));
    }

    // ---------------------------------------------------------------- BR-004 Price at Reserving

    @Test
    @UseCase(id = "UC-002", businessRules = {"BR-004"})
    void reservation_keeps_nightly_price_at_confirmation_and_later_changes_do_not_affect_it() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        enterGuestData("Lea", "Schmid", NEW_EMAIL);
        clickContinue();
        assertThat(details("summary")).containsEntry("Nightly Price", "CHF 180.00");

        // the manager changes the nightly price between summary and confirmation
        setTwinNightlyPrice("200.00");
        clickButton("Confirm Reservation");

        String reservationNumber = details("confirmation").get("Reservation Number");
        assertThat(details("confirmation")).containsEntry("Total Price", "CHF 600.00");
        assertThat(storedReservation(reservationNumber).orElseThrow().nightlyPrice()).isEqualByComparingTo("200.00");
        assertThat(storedReservation(reservationNumber).orElseThrow().totalPrice()).isEqualByComparingTo("600.00");

        // a later change of the nightly price does not change the reservation
        setTwinNightlyPrice("250.00");
        StoredReservation stored = storedReservation(reservationNumber).orElseThrow();
        assertThat(stored.nightlyPrice()).isEqualByComparingTo("200.00");
        assertThat(stored.totalPrice()).isEqualByComparingTo("600.00");
    }

    // ---------------------------------------------------------------- BR-005 Availability at Confirmation

    @Test
    @UseCase(id = "UC-002", businessRules = {"BR-005"})
    void of_two_guests_confirming_the_last_free_room_only_one_gets_it() throws InterruptedException {
        SearchAvailableRoomTypes stay = new SearchAvailableRoomTypes(ARRIVAL, DEPARTURE, 2);
        List<Callable<String>> confirmations = List.of(
                () -> reservationService.reserve(new ReserveRoomOnline(TWIN, stay,
                        new GuestData("Lea", "Schmid", NEW_EMAIL))).reservationNumber(),
                () -> reservationService.reserve(new ReserveRoomOnline(TWIN, stay,
                        new GuestData("Max", "Frei", "max.frei@uc002.example.com"))).reservationNumber());

        List<Object> outcomes = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            for (Future<String> future : executor.invokeAll(confirmations)) {
                try {
                    outcomes.add(future.get());
                }
                catch (ExecutionException e) {
                    outcomes.add(e.getCause());
                }
            }
        }

        assertThat(outcomes).filteredOn(String.class::isInstance).hasSize(1);
        assertThat(outcomes).filteredOn(RoomTypeNoLongerAvailableException.class::isInstance).hasSize(1);
        assertThat(reservedTwinsFrom(ARRIVAL)).isEqualTo(1);
    }

    // ---------------------------------------------------------------- A1: Invalid Guest Data

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Invalid Guest Data", businessRules = {"BR-001"})
    void missing_entries_are_named_and_no_summary_is_shown() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);

        clickContinue();

        assertError(firstName(), "First name is required.");
        assertError(lastName(), "Last name is required.");
        assertError(email(), "Email address is required.");
        assertThat(find(H2.class).withText("Summary").exists()).isFalse();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Invalid Guest Data", businessRules = {"BR-001"})
    void blank_entries_count_as_missing() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);

        enterGuestData("   ", "   ", NEW_EMAIL);
        clickContinue();

        assertError(firstName(), "First name is required.");
        assertError(lastName(), "Last name is required.");
        assertThat(find(H2.class).withText("Summary").exists()).isFalse();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Invalid Guest Data", businessRules = {"BR-001"})
    void names_longer_than_100_characters_are_rejected() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);

        firstName().setValue("F".repeat(101));
        lastName().setValue("L".repeat(101));
        test(email()).setValue(NEW_EMAIL);
        clickContinue();

        assertError(firstName(), "First name can have at most 100 characters (BR-001).");
        assertError(lastName(), "Last name can have at most 100 characters (BR-001).");
        assertThat(find(H2.class).withText("Summary").exists()).isFalse();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Invalid Guest Data", businessRules = {"BR-001"})
    void email_longer_than_255_characters_is_rejected() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);

        test(firstName()).setValue("Lea");
        test(lastName()).setValue("Schmid");
        email().setValue("a".repeat(256 - "@uc002.example.com".length()) + "@uc002.example.com");
        clickContinue();

        assertError(email(), "Email address can have at most 255 characters (BR-001).");
        assertThat(find(H2.class).withText("Summary").exists()).isFalse();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Invalid Guest Data", businessRules = {"BR-001"})
    void email_that_is_not_a_valid_email_address_is_rejected() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);

        enterGuestData("Lea", "Schmid", "lea.schmid.example.com");
        clickContinue();

        assertError(email(), "Email address must be a valid email address (BR-001).");
        assertThat(find(H2.class).withText("Summary").exists()).isFalse();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Invalid Guest Data", businessRules = {"BR-001"})
    void guest_corrects_the_entries_and_continues_to_the_summary() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        enterGuestData("Lea", "Schmid", "lea.schmid.example.com");
        clickContinue();
        assertError(email(), "Email address must be a valid email address (BR-001).");

        test(email()).setValue(NEW_EMAIL);
        clickContinue();

        assertThat(details("summary")).containsEntry("Room Type", "Twin");
    }

    // ---------------------------------------------------------------- A2: Guest Does Not Confirm

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Guest Does Not Confirm")
    void guest_goes_back_to_the_available_room_types_of_the_search() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        enterGuestData("Lea", "Schmid", NEW_EMAIL);
        clickContinue();

        clickButton("Back");

        assertThat(getCurrentView()).isInstanceOf(SearchAvailableRoomTypesView.class);
        assertThat(find(DatePicker.class).withCaption("Arrival Date").single().getValue()).isEqualTo(ARRIVAL);
        assertThat(find(DatePicker.class).withCaption("Departure Date").single().getValue()).isEqualTo(DEPARTURE);
        assertThat(find(IntegerField.class).withCaption("Number of Persons").single().getValue()).isEqualTo(2);
        assertThat(shownRoomTypes()).containsExactly("Double", "Twin", "Family");
        assertNothingStored();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Guest Does Not Confirm")
    void guest_continues_with_another_room_type_after_going_back() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        enterGuestData("Lea", "Schmid", NEW_EMAIL);
        clickContinue();
        clickButton("Back");

        selectRoomType("Double");
        enterGuestData("Lea", "Schmid", NEW_EMAIL);
        clickContinue();

        assertThat(details("summary")).containsEntry("Room Type", "Double");
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Guest Does Not Confirm")
    void guest_ends_the_reservation() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        enterGuestData("Lea", "Schmid", NEW_EMAIL);
        clickContinue();

        clickButton("Cancel");

        assertThat(getCurrentView()).isInstanceOf(SearchAvailableRoomTypesView.class);
        assertThat(find(Grid.class).withId("room-type-grid").exists()).isFalse();
        assertNothingStored();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Guest Does Not Confirm")
    void guest_goes_back_instead_of_entering_the_guest_data() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);

        clickButton("Back");

        assertThat(getCurrentView()).isInstanceOf(SearchAvailableRoomTypesView.class);
        assertThat(find(DatePicker.class).withCaption("Arrival Date").single().getValue()).isEqualTo(ARRIVAL);
        assertThat(find(DatePicker.class).withCaption("Departure Date").single().getValue()).isEqualTo(DEPARTURE);
        assertThat(find(IntegerField.class).withCaption("Number of Persons").single().getValue()).isEqualTo(2);
        assertThat(shownRoomTypes()).containsExactly("Double", "Twin", "Family");
        assertNothingStored();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Guest Does Not Confirm")
    void guest_ends_the_reservation_instead_of_entering_the_guest_data() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        test(firstName()).setValue("Lea");

        clickButton("Cancel");

        assertThat(getCurrentView()).isInstanceOf(SearchAvailableRoomTypesView.class);
        assertThat(find(Grid.class).withId("room-type-grid").exists()).isFalse();
        assertNothingStored();
    }

    // ---------------------------------------------------------------- A3: Room Type No Longer Available

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Room Type No Longer Available", businessRules = {"BR-005"})
    void last_free_room_taken_since_the_search_shows_message_and_available_room_types_again() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        enterGuestData("Lea", "Schmid", NEW_EMAIL);
        clickContinue();

        // another reservation takes the only Twin room for the last night of the stay
        insertCompetingTwinReservation(LocalDate.of(2028, 2, 3), LocalDate.of(2028, 2, 5));
        clickButton("Confirm Reservation");

        assertNotification("The room type Twin is no longer available for this stay.");
        assertThat(getCurrentView()).isInstanceOf(SearchAvailableRoomTypesView.class);
        assertThat(shownRoomTypes()).containsExactly("Double", "Family");
        // failure postconditions
        assertThat(jdbc.sql("select count(*) from guest where email = :email").param("email", NEW_EMAIL)
            .query(Integer.class).single()).isZero();
        assertThat(reservedTwinsFrom(ARRIVAL)).isEqualTo(1);
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Room Type No Longer Available", businessRules = {"BR-002"})
    void returning_guest_is_not_changed_when_the_room_type_is_no_longer_available() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        enterGuestData("Clara Maria", "Brunner-Huber", "clara.brunner@example.com");
        clickContinue();
        insertCompetingTwinReservation(ARRIVAL, DEPARTURE);

        clickButton("Confirm Reservation");

        assertNotification("The room type Twin is no longer available for this stay.");
        // failure postcondition: no guest is changed
        assertThat(jdbc.sql("select first_name || ' ' || last_name from guest where id = 2001")
            .query(String.class).single()).isEqualTo("Clara Brunner");
        assertThat(jdbc.sql("select count(*) from reservation where guest_id = 2001")
            .query(Integer.class).single()).isZero();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Room Type No Longer Available")
    void room_type_deactivated_since_the_search_shows_message_at_the_summary() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        enterGuestData("Lea", "Schmid", NEW_EMAIL);

        // the manager deactivates Twin after the guest selected it
        jdbc.sql("update room_type set active = false where id = :id").param("id", TWIN).update();
        clickContinue();

        assertNotification("The room type Twin is no longer available for this stay.");
        assertThat(getCurrentView()).isInstanceOf(SearchAvailableRoomTypesView.class);
        assertThat(shownRoomTypes()).containsExactly("Double", "Family");
        assertNothingStored();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Room Type No Longer Available")
    void room_type_no_longer_accommodating_the_persons_shows_message_at_the_summary() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        enterGuestData("Lea", "Schmid", NEW_EMAIL);

        // the manager lowers the capacity of Twin below the number of persons after the guest selected it
        jdbc.sql("update room_type set capacity = 1 where id = :id").param("id", TWIN).update();
        clickContinue();

        assertNotification("The room type Twin is no longer available for this stay.");
        assertThat(getCurrentView()).isInstanceOf(SearchAvailableRoomTypesView.class);
        assertThat(shownRoomTypes()).containsExactly("Double", "Family");
        assertNothingStored();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Room Type No Longer Available")
    void guest_selects_another_available_room_type_after_the_message() {
        searchAndSelect("Twin", ARRIVAL, DEPARTURE, 2);
        enterGuestData("Lea", "Schmid", NEW_EMAIL);
        clickContinue();
        insertCompetingTwinReservation(ARRIVAL, DEPARTURE);
        clickButton("Confirm Reservation");

        selectRoomType("Double");
        enterGuestData("Lea", "Schmid", NEW_EMAIL);
        clickContinue();
        clickButton("Confirm Reservation");

        assertThat(details("confirmation")).containsEntry("Room Type", "Double");
    }

    // ---------------------------------------------------------------- A4: Stay No Longer Meets the Rules of the Search

    /** Arrival today at the hotel, which is no longer allowed once midnight has passed (UC-001 BR-002). */
    private static final LocalDate TODAY_ARRIVAL = LocalDate.of(2027, 6, 1);

    private static final LocalDate TODAY_DEPARTURE = LocalDate.of(2027, 6, 3);

    /** 00:05 on 2027-06-02 at the hotel. */
    private static final Instant AFTER_MIDNIGHT = Instant.parse("2027-06-01T22:05:00Z");

    private static final String ARRIVAL_OUTSIDE_WINDOW =
            "Arrival date must be between today and 365 days from today (BR-002).";

    @Test
    @UseCase(id = "UC-002", scenario = "A4: Stay No Longer Meets the Rules of the Search")
    void arrival_date_passed_before_the_summary_returns_to_the_search_with_the_message() {
        searchAndSelect("Twin", TODAY_ARRIVAL, TODAY_DEPARTURE, 2);
        enterGuestData("Lea", "Schmid", NEW_EMAIL);

        HOTEL_CLOCK.set(AFTER_MIDNIGHT);
        clickContinue();

        assertSearchShownWithArrivalOutsideWindow();
        assertNothingStoredFor(TODAY_ARRIVAL);
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A4: Stay No Longer Meets the Rules of the Search")
    void arrival_date_passed_before_the_confirmation_returns_to_the_search_with_the_message() {
        searchAndSelect("Twin", TODAY_ARRIVAL, TODAY_DEPARTURE, 2);
        enterGuestData("Lea", "Schmid", NEW_EMAIL);
        clickContinue();
        assertThat(details("summary")).containsEntry("Arrival Date", "2027-06-01");

        HOTEL_CLOCK.set(AFTER_MIDNIGHT);
        clickButton("Confirm Reservation");

        assertSearchShownWithArrivalOutsideWindow();
        assertNothingStoredFor(TODAY_ARRIVAL);
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A4: Stay No Longer Meets the Rules of the Search")
    void guest_searches_again_and_reserves_after_the_stay_no_longer_met_the_rules() {
        searchAndSelect("Twin", TODAY_ARRIVAL, TODAY_DEPARTURE, 2);
        enterGuestData("Lea", "Schmid", NEW_EMAIL);
        HOTEL_CLOCK.set(AFTER_MIDNIGHT);
        clickContinue();

        // use case continues at step 1
        String reservationNumber = reserve("Twin", ARRIVAL, DEPARTURE, NEW_EMAIL);

        assertThat(storedReservation(reservationNumber)).isPresent();
    }

    private void assertSearchShownWithArrivalOutsideWindow() {
        assertThat(getCurrentView()).isInstanceOf(SearchAvailableRoomTypesView.class);
        DatePicker arrival = find(DatePicker.class).withCaption("Arrival Date").single();
        assertThat(arrival.getValue()).isEqualTo(TODAY_ARRIVAL);
        assertThat(find(DatePicker.class).withCaption("Departure Date").single().getValue())
            .isEqualTo(TODAY_DEPARTURE);
        assertThat(find(IntegerField.class).withCaption("Number of Persons").single().getValue()).isEqualTo(2);
        assertError(arrival, ARRIVAL_OUTSIDE_WINDOW);
        assertThat(find(Grid.class).withId("room-type-grid").exists()).isFalse();
    }

    private void assertNothingStoredFor(LocalDate arrival) {
        assertThat(jdbc.sql("select count(*) from reservation where arrival_date = :arrival")
            .param("arrival", arrival)
            .query(Integer.class)
            .single()).isZero();
        assertThat(jdbc.sql("select count(*) from guest where email = :email").param("email", NEW_EMAIL)
            .query(Integer.class).single()).isZero();
    }

    // ---------------------------------------------------------------- helpers

    private void searchAndSelect(String roomType, LocalDate arrival, LocalDate departure, int persons) {
        navigate(SearchAvailableRoomTypesView.class);
        test(find(DatePicker.class).withCaption("Arrival Date").single()).setValue(arrival);
        test(find(DatePicker.class).withCaption("Departure Date").single()).setValue(departure);
        test(find(IntegerField.class).withCaption("Number of Persons").single()).setValue(persons);
        test(find(Button.class).withText("Search").single()).click();
        selectRoomType(roomType);
    }

    @SuppressWarnings("unchecked")
    private void selectRoomType(String roomType) {
        Grid<RoomTypeOffer> grid = find(Grid.class).id("room-type-grid");
        var tester = test(grid);
        for (int row = 0; row < tester.size(); row++) {
            if (tester.getRow(row).name().equals(roomType)) {
                Component reserve = tester.getCellComponent(row, "reserve");
                assertThat(reserve).isInstanceOf(Button.class);
                assertThat(((Button) reserve).getAriaLabel()).contains("Reserve " + roomType);
                test((Button) reserve).click();
                assertThat(getCurrentView()).isInstanceOf(ReserveRoomOnlineView.class);
                return;
            }
        }
        throw new AssertionError(roomType + " is not shown as available");
    }

    private String reserve(String roomType, LocalDate arrival, LocalDate departure, String email) {
        searchAndSelect(roomType, arrival, departure, 2);
        enterGuestData("Lea", "Schmid", email);
        clickContinue();
        clickButton("Confirm Reservation");
        return details("confirmation").get("Reservation Number");
    }

    private TextField firstName() {
        return find(TextField.class).withCaption("First Name").single();
    }

    private TextField lastName() {
        return find(TextField.class).withCaption("Last Name").single();
    }

    private EmailField email() {
        return find(EmailField.class).withCaption("Email Address").single();
    }

    private void enterGuestData(String first, String last, String mail) {
        test(firstName()).setValue(first);
        test(lastName()).setValue(last);
        test(email()).setValue(mail);
    }

    private void clickContinue() {
        clickButton("Continue");
    }

    private void clickButton(String text) {
        test(find(Button.class).withText(text).single()).click();
    }

    /** The terms and descriptions of a summary or confirmation, in their order. */
    private Map<String, String> details(String id) {
        Div wrapper = find(Div.class).id(id);
        DescriptionList list = (DescriptionList) wrapper.getChildren().findFirst().orElseThrow();
        Map<String, String> details = new LinkedHashMap<>();
        List<Component> children = list.getChildren().toList();
        for (int i = 0; i < children.size(); i += 2) {
            details.put(((DescriptionList.Term) children.get(i)).getText(),
                    ((DescriptionList.Description) children.get(i + 1)).getText());
        }
        return details;
    }

    @SuppressWarnings("unchecked")
    private List<String> shownRoomTypes() {
        Grid<RoomTypeOffer> grid = find(Grid.class).id("room-type-grid");
        var tester = test(grid);
        List<String> names = new ArrayList<>();
        for (int row = 0; row < tester.size(); row++) {
            names.add(tester.getRow(row).name());
        }
        return names;
    }

    private void setTwinNightlyPrice(String price) {
        jdbc.sql("update room_type set nightly_price = :price where id = :id")
            .param("price", new BigDecimal(price))
            .param("id", TWIN)
            .update();
    }

    private void insertCompetingTwinReservation(LocalDate arrival, LocalDate departure) {
        long nights = arrival.until(departure).getDays();
        jdbc.sql("""
                insert into reservation (reservation_number, guest_id, room_type_id, arrival_date, departure_date,
                    number_of_persons, nightly_price, total_price, status, created_at)
                values ('T2901', 1001, :roomType, :arrival, :departure, 2, 180.00, :total, 'RESERVED',
                    timestamp '2027-06-01 09:00:00')
                """)
            .param("roomType", TWIN)
            .param("arrival", arrival)
            .param("departure", departure)
            .param("total", new BigDecimal("180.00").multiply(BigDecimal.valueOf(nights)))
            .update();
    }

    private int reservationsFrom(LocalDate arrival) {
        return jdbc.sql("select count(*) from reservation where arrival_date >= :arrival")
            .param("arrival", arrival)
            .query(Integer.class)
            .single();
    }

    private int reservedTwinsFrom(LocalDate arrival) {
        return jdbc.sql("""
                select count(*) from reservation
                where room_type_id = :roomType and arrival_date >= :arrival and status = 'RESERVED'
                """)
            .param("roomType", TWIN)
            .param("arrival", arrival)
            .query(Integer.class)
            .single();
    }

    private void assertNothingStored() {
        assertThat(reservationsFrom(ARRIVAL)).isZero();
        assertThat(jdbc.sql("select count(*) from guest where email = :email").param("email", NEW_EMAIL)
            .query(Integer.class).single()).isZero();
    }

    private Optional<StoredReservation> storedReservation(String reservationNumber) {
        return jdbc.sql("""
                select r.room_type_id, r.arrival_date, r.departure_date, r.number_of_persons, r.nightly_price,
                       r.total_price, r.status, r.created_at, g.id, g.first_name, g.last_name, g.email
                from reservation r join guest g on g.id = r.guest_id
                where r.reservation_number = :number
                """)
            .param("number", reservationNumber)
            .query((rs, rowNum) -> new StoredReservation(rs.getLong(1), rs.getObject(2, LocalDate.class),
                    rs.getObject(3, LocalDate.class), rs.getInt(4), rs.getBigDecimal(5), rs.getBigDecimal(6),
                    rs.getString(7), rs.getObject(8, LocalDateTime.class), rs.getLong(9), rs.getString(10),
                    rs.getString(11), rs.getString(12)))
            .optional();
    }

    private static void assertError(HasValidation field, String message) {
        assertThat(field.isInvalid()).isTrue();
        assertThat(field.getErrorMessage()).isEqualTo(message);
    }

    private void assertNotification(String message) {
        List<Notification> notifications = find(Notification.class).all();
        assertThat(notifications).isNotEmpty();
        assertThat(test(notifications.getLast()).getText()).isEqualTo(message);
    }

    /** A clock the test can move; the services read it on every call. */
    private static final class MovableClock extends Clock {

        private volatile Instant instant;

        private final ZoneId zone;

        MovableClock(Instant instant, ZoneId zone) {
            this.instant = instant;
            this.zone = zone;
        }

        void set(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new MovableClock(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }

    }

    private record StoredReservation(long roomTypeId, LocalDate arrivalDate, LocalDate departureDate,
            int numberOfPersons, BigDecimal nightlyPrice, BigDecimal totalPrice, String status,
            LocalDateTime createdAt, long guestId, String guestFirstName, String guestLastName,
            String guestEmail) {
    }

}
