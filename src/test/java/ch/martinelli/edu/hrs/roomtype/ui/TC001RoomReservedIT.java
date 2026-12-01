package ch.martinelli.edu.hrs.roomtype.ui;

import ch.martinelli.edu.hrs.usecase.TestCase;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.assertions.PlaywrightAssertions;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.vaadin.addons.dramafinder.AbstractBasePlaywrightIT;
import org.vaadin.addons.dramafinder.element.ButtonElement;
import org.vaadin.addons.dramafinder.element.DatePickerElement;
import org.vaadin.addons.dramafinder.element.EmailFieldElement;
import org.vaadin.addons.dramafinder.element.GridElement;
import org.vaadin.addons.dramafinder.element.IntegerFieldElement;
import org.vaadin.addons.dramafinder.element.TextFieldElement;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Executes test case TC-001 Room Reserved (docs/test_cases/TC-001-room-reserved.md): a new guest searches the
 * available room types (UC-001), reserves the last free room of "Twin" online (UC-002), and receives a reservation
 * number. Test data: {@code R__uc001_search_available_room_types.sql}.
 * AssertJ's assertThat checks values; PlaywrightAssertions.assertThat checks locators and retries.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@TestCase(id = "TC-001", useCases = {"UC-001", "UC-002"})
class TC001RoomReservedIT extends AbstractBasePlaywrightIT {

    /** Today is fixed at 2027-06-01 at the hotel (Europe/Zurich). */
    @TestBean
    Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2027-06-01T08:00:00Z"), ZoneId.of("Europe/Zurich"));
    }

    private static final LocalDate ARRIVAL = LocalDate.of(2027, 9, 1);

    private static final LocalDate DEPARTURE = LocalDate.of(2027, 9, 3);

    private static final String PERSONS = "2";

    private static final String EMAIL = "clara.weber@example.com";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcClient jdbc;

    /** The reservation number the confirmation of step 7 shows; null until the journey reaches step 7. */
    private String reservationNumber;

    @Override
    public String getUrl() {
        return String.format("http://localhost:%d/", port);
    }

    @Override
    public String getView() {
        // Route of the search for available room types (step 1)
        return "";
    }

    @Test
    @DisplayName("TC-001: A new guest reserves the last free room of an available room type online")
    void room_reserved() {
        // Step 1: Search available room types
        searchAvailableRoomTypes();

        // Step 2: Verify room types offered
        verifyRoomTypesOffered();

        // Step 3: Select room type
        selectRoomType("Twin");

        // Step 4: Enter guest data
        enterGuestData("Clara", "Weber", EMAIL);

        // Step 5: Verify reservation summary
        verifyReservationSummary();

        // Step 6: Confirm reservation
        confirmReservation();

        // Step 7: Verify reservation confirmed — Validation 1: a non-empty reservation number
        verifyReservationConfirmed();

        // Validation 2: Last free room taken
        verifyLastFreeRoomTaken();
    }

    private void searchAvailableRoomTypes() {
        PlaywrightAssertions.assertThat(
                page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Search Available Room Types")))
            .isVisible();
        DatePickerElement.getByLabel(page, "Arrival Date").setValue(ARRIVAL);
        DatePickerElement.getByLabel(page, "Departure Date").setValue(DEPARTURE);
        IntegerFieldElement.getByLabel(page, "Number of Persons").setValue(PERSONS);
        ButtonElement.getByText(page, "Search").click();
    }

    private void verifyRoomTypesOffered() {
        GridElement grid = GridElement.getById(page, "room-type-grid");
        grid.assertVisible();
        grid.waitForGridToStopLoading();
        // "Twin" before "Family"; "Double" is not listed
        grid.assertRowCount(2);
        assertOffer(grid, 0, "Twin", "180.00", "360.00");
        assertOffer(grid, 1, "Family", "250.00", "500.00");
    }

    private void verifyLastFreeRoomTaken() {
        // The confirmation offers no path back to the search, so open it like a new visit
        page.navigate(getUrl() + getView());
        searchAvailableRoomTypes();

        GridElement grid = GridElement.getById(page, "room-type-grid");
        grid.assertVisible();
        grid.waitForGridToStopLoading();
        // "Family" only: the reservation of step 6 occupies the only room of "Twin"
        grid.assertCellContent(0, "Room Type", "Family");
        grid.assertRowCount(1);
    }

    private static void assertOffer(GridElement grid, int row, String roomType, String nightlyPrice,
            String totalPrice) {
        grid.assertCellContent(row, "Room Type", roomType);
        PlaywrightAssertions.assertThat(grid.findCell(row, "Nightly Price").orElseThrow().getCellContentLocator())
            .hasText(price(nightlyPrice));
        PlaywrightAssertions.assertThat(grid.findCell(row, "Total Price").orElseThrow().getCellContentLocator())
            .hasText(price(totalPrice));
    }

    private void selectRoomType(String roomType) {
        ButtonElement.getByText(page, "Reserve " + roomType).click();
        // The system asks for the guest's data
        TextFieldElement.getByLabel(page, "First Name").assertVisible();
        TextFieldElement.getByLabel(page, "Last Name").assertVisible();
        EmailFieldElement.getByLabel(page, "Email Address").assertVisible();
    }

    private void enterGuestData(String firstName, String lastName, String email) {
        TextFieldElement.getByLabel(page, "First Name").setValue(firstName);
        TextFieldElement.getByLabel(page, "Last Name").setValue(lastName);
        EmailFieldElement.getByLabel(page, "Email Address").setValue(email);
        ButtonElement.getByText(page, "Continue").click();
    }

    private void verifyReservationSummary() {
        PlaywrightAssertions.assertThat(heading("Summary")).isVisible();
        // Twin, 2027-09-01, 2027-09-03, 2 persons, nightly price 180.00, total price 360.00
        PlaywrightAssertions.assertThat(page.getByRole(AriaRole.DEFINITION)).hasText(new Pattern[] {
                exact("Twin"), exact("2027-09-01"), exact("2027-09-03"), exact(PERSONS),
                price("180.00"), price("360.00")});
    }

    private void confirmReservation() {
        ButtonElement.getByText(page, "Confirm Reservation").click();
    }

    private void verifyReservationConfirmed() {
        PlaywrightAssertions.assertThat(heading("Reservation Confirmed")).isVisible();
        // A non-empty reservation number, Twin, 2027-09-01, 2027-09-03, 2 persons, total price 360.00
        PlaywrightAssertions.assertThat(page.getByRole(AriaRole.DEFINITION)).hasText(new Pattern[] {
                Pattern.compile("^\\s*\\S.*$"), exact("Twin"), exact("2027-09-01"), exact("2027-09-03"),
                exact(PERSONS), price("360.00")});
        // Validation 1: the reservation number shown is non-empty; it identifies the reservation of step 6
        reservationNumber = page.getByRole(AriaRole.DEFINITION).first().textContent().strip();
        assertThat(reservationNumber).isNotEmpty();
    }

    private Locator heading(String name) {
        return page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName(name).setExact(true));
    }

    private static Pattern exact(String text) {
        return Pattern.compile("^\\s*" + escape(text) + "\\s*$");
    }

    /** The amount the test case states; a currency label in front of it is the UI's presentation. */
    private static Pattern price(String amount) {
        return Pattern.compile("^\\D*" + escape(amount) + "\\s*$");
    }

    /** Playwright evaluates the pattern as a JavaScript regex, which has no {@code \\Q...\\E} quoting. */
    private static String escape(String text) {
        return text.replaceAll("[.\\\\^$|?*+()\\[\\]{}-]", "\\\\$0");
    }

    @AfterEach
    void cleanUpTestCaseData() {
        // Postconditions: the reservation with the number shown in step 7 is deleted before the guest it belongs
        // to. Idempotent and limited to the data this test case created; the UI offers no way to remove a
        // reservation or a guest. A run that failed before step 7 knows no number and removes by guest.
        if (reservationNumber != null) {
            jdbc.sql("delete from reservation where reservation_number = :number")
                .param("number", reservationNumber)
                .update();
        }
        jdbc.sql("""
                delete from reservation
                where guest_id in (select id from guest where lower(email) = :email)
                """).param("email", EMAIL).update();
        jdbc.sql("delete from guest where lower(email) = :email").param("email", EMAIL).update();
    }

}
