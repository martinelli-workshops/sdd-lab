package ch.martinelli.edu.hrs.roomtype.ui;

import ch.martinelli.edu.hrs.core.ui.HrsBrowserlessTest;
import ch.martinelli.edu.hrs.roomtype.domain.RoomTypeOffer;
import ch.martinelli.edu.hrs.usecase.UseCase;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.textfield.IntegerField;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.convention.TestBean;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-001 Search Available Room Types, tested through the view against the real service and database.
 * Test data: {@code R__uc001_search_available_room_types.sql}.
 */
class UC001SearchAvailableRoomTypesTest extends HrsBrowserlessTest {

    /**
     * 2027-05-31 22:30 UTC is already 2027-06-01 00:30 in Zurich: "today" is 2027-06-01 at the hotel (BR-002)
     * while the UTC date is still 2027-05-31.
     */
    private static final Instant NOW = Instant.parse("2027-05-31T22:30:00Z");

    private static final LocalDate TODAY = LocalDate.of(2027, 6, 1);

    @TestBean
    Clock clock;

    static Clock clock() {
        return Clock.fixed(NOW, ZoneId.of("Europe/Zurich"));
    }

    private DatePicker arrivalDate;

    private DatePicker departureDate;

    private IntegerField numberOfPersons;

    @BeforeEach
    void openSearch() {
        navigate(SearchAvailableRoomTypesView.class);
        arrivalDate = find(DatePicker.class).withCaption("Arrival Date").single();
        departureDate = find(DatePicker.class).withCaption("Departure Date").single();
        numberOfPersons = find(IntegerField.class).withCaption("Number of Persons").single();
    }

    // ---------------------------------------------------------------- Main Success Scenario

    @Test
    @UseCase(id = "UC-001")
    void search_asks_for_arrival_departure_and_number_of_persons() {
        assertThat(arrivalDate.isVisible()).isTrue();
        assertThat(departureDate.isVisible()).isTrue();
        assertThat(numberOfPersons.isVisible()).isTrue();
        assertThat(find(Button.class).withText("Search").exists()).isTrue();
        assertThat(resultShown()).isFalse();
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-004", "BR-005", "BR-006", "BR-007"})
    void search_shows_available_room_types_with_prices_in_order() {
        search(LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 4), 1);

        assertThat(resultShown()).isTrue();
        assertThat(rows()).containsExactly(
                offer("Single", 1, "120.00", "360.00"),
                offer("Double", 2, "180.00", "540.00"),
                offer("Twin", 2, "180.00", "540.00"),
                offer("Family", 4, "250.00", "750.00"));
        assertNoNotification();
    }

    // ---------------------------------------------------------------- BR-004 Capacity

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-004"})
    void room_types_with_capacity_below_number_of_persons_are_not_offered() {
        search(LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 4), 2);

        assertThat(names()).containsExactly("Double", "Twin", "Family");
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-004"})
    void room_type_whose_capacity_equals_number_of_persons_is_offered() {
        search(LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 4), 4);

        assertThat(names()).containsExactly("Family");
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-004"})
    void inactive_room_type_is_not_offered() {
        // Suite (capacity 6) is deactivated; Junior Suite has no active room
        search(LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 4), 1);

        assertThat(names()).doesNotContain("Suite", "Junior Suite");
    }

    // ---------------------------------------------------------------- BR-005 Availability

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-005"})
    void out_of_service_room_counts_as_active_room() {
        // Single: one reservation on 2027-10-01, two active rooms of which one is Out of Service
        search(LocalDate.of(2027, 10, 1), LocalDate.of(2027, 10, 2), 1);

        assertThat(names()).contains("Single");
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-005"})
    void reserved_and_checked_in_reservations_occupy_rooms() {
        // Single: one Reserved and one Checked In reservation on 2027-10-05, two active rooms
        search(LocalDate.of(2027, 10, 5), LocalDate.of(2027, 10, 6), 1);

        assertThat(names()).containsExactly("Double", "Twin", "Family");
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-005"})
    void deactivated_room_does_not_count_and_other_statuses_do_not_occupy_rooms() {
        // Double: one Reserved reservation, one active and one deactivated room.
        // Twin: only Cancelled, Checked Out, and No-Show reservations on the same nights.
        search(LocalDate.of(2027, 9, 1), LocalDate.of(2027, 9, 3), 2);

        assertThat(names()).containsExactly("Twin", "Family");
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-001", "BR-005"})
    void stay_from_departure_day_of_reservation_is_available() {
        // Family is booked for the nights 2027-08-10 and 2027-08-11; 2027-08-12 is its departure day
        search(LocalDate.of(2027, 8, 12), LocalDate.of(2027, 8, 14), 4);

        assertThat(names()).containsExactly("Family");
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-001", "BR-005"})
    void stay_ending_on_arrival_day_of_reservation_is_available() {
        // The night before the departure date 2027-08-10 is 2027-08-09, which Family has free
        search(LocalDate.of(2027, 8, 8), LocalDate.of(2027, 8, 10), 4);

        assertThat(names()).containsExactly("Family");
    }

    // ---------------------------------------------------------------- BR-006 Total Price

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-003", "BR-006"})
    void total_price_of_thirty_nights_is_thirty_times_nightly_price() {
        search(LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 31), 1);

        assertThat(rows()).contains(offer("Single", 1, "120.00", "3600.00"));
    }

    // ---------------------------------------------------------------- BR-002 Reservation Window

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-002"})
    void arrival_today_at_the_hotel_is_accepted() {
        search(TODAY, TODAY.plusDays(1), 1);

        assertThat(arrivalDate.isInvalid()).isFalse();
        assertThat(names()).containsExactly("Single", "Double", "Twin", "Family");
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-002"})
    void arrival_365_days_after_today_is_accepted() {
        search(TODAY.plusDays(365), TODAY.plusDays(366), 1);

        assertThat(arrivalDate.isInvalid()).isFalse();
        assertThat(resultShown()).isTrue();
    }

    // ---------------------------------------------------------------- A1: Invalid Search Criteria

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Invalid Search Criteria")
    void missing_criteria_show_a_message_for_every_criterion() {
        clickSearch();

        assertError(arrivalDate, "Arrival date is required.");
        assertError(departureDate, "Departure date is required.");
        assertError(numberOfPersons, "Number of persons is required.");
        assertThat(resultShown()).isFalse();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Invalid Search Criteria", businessRules = {"BR-001"})
    void departure_on_arrival_date_is_rejected() {
        search(LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 1), 1);

        assertError(departureDate, "Departure date must be after the arrival date (BR-001).");
        assertThat(resultShown()).isFalse();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Invalid Search Criteria", businessRules = {"BR-001"})
    void departure_before_arrival_date_is_rejected() {
        search(LocalDate.of(2027, 7, 4), LocalDate.of(2027, 7, 1), 1);

        assertError(departureDate, "Departure date must be after the arrival date (BR-001).");
        assertThat(resultShown()).isFalse();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Invalid Search Criteria", businessRules = {"BR-002"})
    void arrival_before_today_at_the_hotel_is_rejected() {
        // 2027-05-31 is still the UTC date, but yesterday at the hotel
        search(TODAY.minusDays(1), TODAY.plusDays(1), 1);

        assertError(arrivalDate, "Arrival date must be between today and 365 days from today (BR-002).");
        assertThat(resultShown()).isFalse();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Invalid Search Criteria", businessRules = {"BR-002"})
    void arrival_more_than_365_days_after_today_is_rejected() {
        search(TODAY.plusDays(366), TODAY.plusDays(367), 1);

        assertError(arrivalDate, "Arrival date must be between today and 365 days from today (BR-002).");
        assertThat(resultShown()).isFalse();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Invalid Search Criteria", businessRules = {"BR-003"})
    void stay_of_31_nights_is_rejected() {
        search(LocalDate.of(2027, 7, 1), LocalDate.of(2027, 8, 1), 1);

        assertError(departureDate,
                "A stay can have at most 30 nights; longer stays are reserved at the reception (BR-003).");
        assertThat(resultShown()).isFalse();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Invalid Search Criteria", businessRules = {"BR-004"})
    void zero_persons_is_rejected() {
        search(LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 4), 0);

        assertError(numberOfPersons, "Number of persons must be at least 1 (BR-004).");
        assertThat(resultShown()).isFalse();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Invalid Search Criteria", businessRules = {"BR-001", "BR-002", "BR-004"})
    void every_broken_rule_is_shown_at_its_criterion() {
        search(TODAY.minusDays(1), TODAY.minusDays(1), 0);

        assertError(arrivalDate, "Arrival date must be between today and 365 days from today (BR-002).");
        assertError(departureDate, "Departure date must be after the arrival date (BR-001).");
        assertError(numberOfPersons, "Number of persons must be at least 1 (BR-004).");
        assertThat(resultShown()).isFalse();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Invalid Search Criteria", businessRules = {"BR-001"},
            requirements = {"NFR-008"})
    void broken_rule_is_shown_at_the_field_before_searching() {
        // ADR-002: the guest sees the error at the field while filling in the form
        test(arrivalDate).setValue(LocalDate.of(2027, 7, 4));
        test(departureDate).setValue(LocalDate.of(2027, 7, 1));

        assertError(departureDate, "Departure date must be after the arrival date (BR-001).");
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Invalid Search Criteria", businessRules = {"BR-003"})
    void search_continues_after_correcting_the_criteria() {
        search(LocalDate.of(2027, 7, 1), LocalDate.of(2027, 8, 1), 1);
        assertThat(departureDate.isInvalid()).isTrue();

        test(departureDate).setValue(LocalDate.of(2027, 7, 4));
        clickSearch();

        assertThat(departureDate.isInvalid()).isFalse();
        assertThat(names()).containsExactly("Single", "Double", "Twin", "Family");
    }

    // ---------------------------------------------------------------- Restricted fields (ADR-002)

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-002"}, requirements = {"NFR-008"})
    void arrival_date_picker_offers_only_the_reservation_window() {
        assertThat(arrivalDate.getMin()).isEqualTo(TODAY);
        assertThat(arrivalDate.getMax()).isEqualTo(TODAY.plusDays(365));
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-001", "BR-003"}, requirements = {"NFR-008"})
    void departure_date_picker_offers_only_one_to_thirty_nights_after_arrival() {
        test(arrivalDate).setValue(LocalDate.of(2027, 7, 1));

        assertThat(departureDate.getMin()).isEqualTo(LocalDate.of(2027, 7, 2));
        assertThat(departureDate.getMax()).isEqualTo(LocalDate.of(2027, 7, 31));
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-001", "BR-003"}, requirements = {"NFR-008"})
    void departure_date_limits_follow_a_changed_arrival_date() {
        test(arrivalDate).setValue(LocalDate.of(2027, 7, 1));
        test(arrivalDate).setValue(LocalDate.of(2027, 9, 15));

        assertThat(departureDate.getMin()).isEqualTo(LocalDate.of(2027, 9, 16));
        assertThat(departureDate.getMax()).isEqualTo(LocalDate.of(2027, 10, 15));
    }

    @Test
    @UseCase(id = "UC-001", businessRules = {"BR-004"}, requirements = {"NFR-008"})
    void number_of_persons_field_does_not_go_below_one() {
        assertThat(numberOfPersons.getMin()).isEqualTo(1);
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Invalid Search Criteria",
            businessRules = {"BR-001", "BR-002", "BR-003", "BR-004"}, requirements = {"NFR-008"})
    void typed_value_outside_the_limits_shows_the_message_of_the_rule() {
        // the fields' own validation shows the same messages as the service (ADR-002)
        assertThat(arrivalDate.getI18n().getMinErrorMessage())
            .isEqualTo("Arrival date must be between today and 365 days from today (BR-002).");
        assertThat(arrivalDate.getI18n().getMaxErrorMessage())
            .isEqualTo("Arrival date must be between today and 365 days from today (BR-002).");
        assertThat(departureDate.getI18n().getMinErrorMessage())
            .isEqualTo("Departure date must be after the arrival date (BR-001).");
        assertThat(departureDate.getI18n().getMaxErrorMessage())
            .isEqualTo("A stay can have at most 30 nights; longer stays are reserved at the reception (BR-003).");
        assertThat(numberOfPersons.getI18n().getMinErrorMessage())
            .isEqualTo("Number of persons must be at least 1 (BR-004).");
    }

    // ---------------------------------------------------------------- A2: No Room Type Accommodates

    @Test
    @UseCase(id = "UC-001", scenario = "A2: No Room Type Accommodates the Number of Persons",
            businessRules = {"BR-004"})
    void more_persons_than_largest_active_capacity_shows_largest_capacity() {
        // the deactivated Suite (capacity 6) does not count
        search(LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 4), 5);

        assertNotification("No room type accommodates 5 persons. The largest room type accommodates 4 persons.");
        assertThat(resultShown()).isFalse();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: No Room Type Accommodates the Number of Persons",
            businessRules = {"BR-004"})
    void search_continues_after_lowering_the_number_of_persons() {
        search(LocalDate.of(2027, 7, 1), LocalDate.of(2027, 7, 4), 5);
        assertNotification("No room type accommodates 5 persons. The largest room type accommodates 4 persons.");

        test(numberOfPersons).setValue(4);
        clickSearch();

        assertThat(names()).containsExactly("Family");
    }

    // ---------------------------------------------------------------- A3: No Room Type Available

    @Test
    @UseCase(id = "UC-001", scenario = "A3: No Room Type Available", businessRules = {"BR-005"})
    void no_free_room_for_a_night_of_the_stay_shows_message() {
        // Family, the only room type for 4 persons, is booked for the night 2027-08-11
        search(LocalDate.of(2027, 8, 11), LocalDate.of(2027, 8, 13), 4);

        assertNotification("No room type is available for this stay.");
        assertThat(resultShown()).isFalse();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A3: No Room Type Available", businessRules = {"BR-001", "BR-005"})
    void arrival_night_of_a_reservation_is_a_night_of_the_stay() {
        // the stay's last night 2027-08-10 is the first night of the Family reservation
        search(LocalDate.of(2027, 8, 8), LocalDate.of(2027, 8, 11), 4);

        assertNotification("No room type is available for this stay.");
        assertThat(resultShown()).isFalse();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A3: No Room Type Available")
    void search_continues_after_changing_the_stay() {
        search(LocalDate.of(2027, 8, 11), LocalDate.of(2027, 8, 13), 4);
        assertNotification("No room type is available for this stay.");

        test(departureDate).setValue(LocalDate.of(2027, 8, 14));
        test(arrivalDate).setValue(LocalDate.of(2027, 8, 12));
        clickSearch();

        assertThat(names()).containsExactly("Family");
    }

    // ---------------------------------------------------------------- helpers

    private void search(LocalDate arrival, LocalDate departure, int persons) {
        test(arrivalDate).setValue(arrival);
        test(departureDate).setValue(departure);
        test(numberOfPersons).setValue(persons);
        clickSearch();
    }

    private void clickSearch() {
        test(find(Button.class).withText("Search").single()).click();
    }

    /** The rows as the guest sees them: name, capacity, nightly price, and total price. */
    @SuppressWarnings("unchecked")
    private List<ShownOffer> rows() {
        assertThat(resultShown()).as("result shown").isTrue();
        Grid<RoomTypeOffer> grid = find(Grid.class).id("room-type-grid");
        var tester = test(grid);
        List<ShownOffer> rows = new ArrayList<>();
        for (int i = 0; i < tester.size(); i++) {
            RoomTypeOffer row = tester.getRow(i);
            rows.add(new ShownOffer(row.name(), row.capacity(), amount(row.nightlyPrice()),
                    amount(row.totalPrice())));
        }
        return rows;
    }

    /** The query finds visible components only: the result grid is shown once a search has found room types. */
    private boolean resultShown() {
        return find(Grid.class).withId("room-type-grid").exists();
    }

    private List<String> names() {
        return rows().stream().map(ShownOffer::name).toList();
    }

    private static ShownOffer offer(String name, int capacity, String nightlyPrice, String totalPrice) {
        return new ShownOffer(name, capacity, amount(new BigDecimal(nightlyPrice)), amount(new BigDecimal(totalPrice)));
    }

    /** CHF amounts compared by value, independent of their scale. */
    private static BigDecimal amount(BigDecimal value) {
        return value.stripTrailingZeros();
    }

    private static void assertError(com.vaadin.flow.component.HasValidation field, String message) {
        assertThat(field.isInvalid()).isTrue();
        assertThat(field.getErrorMessage()).isEqualTo(message);
    }

    private void assertNotification(String message) {
        List<Notification> notifications = find(Notification.class).all();
        assertThat(notifications).isNotEmpty();
        assertThat(test(notifications.getLast()).getText()).isEqualTo(message);
    }

    private void assertNoNotification() {
        assertThat(find(Notification.class).exists()).isFalse();
    }

    private record ShownOffer(String name, int capacity, BigDecimal nightlyPrice, BigDecimal totalPrice) {
    }

}
