package ch.martinelli.edu.hrs.roomtype.ui;

import ch.martinelli.edu.hrs.roomtype.domain.InvalidSearchCriteriaException;
import ch.martinelli.edu.hrs.roomtype.domain.NoRoomTypeAccommodatesException;
import ch.martinelli.edu.hrs.roomtype.domain.NoRoomTypeAvailableException;
import ch.martinelli.edu.hrs.roomtype.domain.RoomTypeOffer;
import ch.martinelli.edu.hrs.roomtype.domain.RoomTypeService;
import ch.martinelli.edu.hrs.roomtype.domain.SearchAvailableRoomTypes;
import ch.martinelli.edu.hrs.roomtype.domain.SearchCriterionViolation;
import com.vaadin.flow.component.HasValidation;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.binder.ValidationException;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** UC-001 Search Available Room Types. */
@Route("")
@PageTitle("Search Available Room Types")
public class SearchAvailableRoomTypesView extends VerticalLayout {

    private static final int RESERVATION_WINDOW_DAYS = 365;

    private static final int MAX_NIGHTS = 30;

    private final transient RoomTypeService roomTypeService;

    private final transient Clock clock;

    private final DatePicker arrivalDate = new DatePicker("Arrival Date");

    private final DatePicker departureDate = new DatePicker("Departure Date");

    private final IntegerField numberOfPersons = new IntegerField("Number of Persons");

    private final Grid<RoomTypeOffer> grid = new Grid<>(RoomTypeOffer.class, false);

    private final Binder<SearchAvailableRoomTypes> binder = new Binder<>(SearchAvailableRoomTypes.class);

    public SearchAvailableRoomTypesView(RoomTypeService roomTypeService, Clock clock) {
        this.roomTypeService = roomTypeService;
        this.clock = clock;
        setMaxWidth("60rem");

        arrivalDate.setRequiredIndicatorVisible(true);
        departureDate.setRequiredIndicatorVisible(true);
        numberOfPersons.setRequiredIndicatorVisible(true);
        numberOfPersons.setStepButtonsVisible(true);
        bindSearchCriteria();

        Button search = new Button("Search", event -> search());
        search.addThemeVariants(ButtonVariant.PRIMARY);
        search.addClickShortcut(Key.ENTER);

        FormLayout form = new FormLayout(arrivalDate, departureDate, numberOfPersons);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("30em", 3));

        grid.setId("room-type-grid");
        grid.addColumn(RoomTypeOffer::name).setHeader("Room Type").setKey("name").setFlexGrow(2);
        grid.addColumn(RoomTypeOffer::capacity).setHeader("Capacity").setKey("capacity")
            .setTextAlign(ColumnTextAlign.END);
        grid.addColumn(offer -> formatPrice(offer.nightlyPrice())).setHeader("Nightly Price")
            .setKey("nightlyPrice").setTextAlign(ColumnTextAlign.END);
        grid.addColumn(offer -> formatPrice(offer.totalPrice())).setHeader("Total Price")
            .setKey("totalPrice").setTextAlign(ColumnTextAlign.END);
        grid.addThemeVariants(GridVariant.WRAP_CELL_CONTENT);
        grid.setAllRowsVisible(true);
        grid.setVisible(false);

        add(new H1("Search Available Room Types"), form, search, grid);
    }

    /**
     * ADR-001: checks the search criteria in the form, with the messages of the service (A1).
     */
    private void bindSearchCriteria() {
        // UC-001 BR-002: Arrival is today or later and at most 365 days after today.
        binder.forField(arrivalDate)
            .asRequired("Arrival date is required.")
            .withValidator(this::isInReservationWindow,
                    "Arrival date must be between today and 365 days from today (BR-002).")
            .bind("arrivalDate");

        // UC-001 BR-001: The departure date must be after the arrival date.
        // UC-001 BR-003: A stay searched online has at most 30 nights.
        var departureBinding = binder.forField(departureDate)
            .asRequired("Departure date is required.")
            .withValidator(departure -> arrivalDate.isEmpty() || departure.isAfter(arrivalDate.getValue()),
                    "Departure date must be after the arrival date (BR-001).")
            .withValidator(departure -> arrivalDate.isEmpty()
                    || ChronoUnit.DAYS.between(arrivalDate.getValue(), departure) <= MAX_NIGHTS,
                    "A stay can have at most 30 nights; longer stays are reserved at the reception (BR-003).")
            .bind("departureDate");

        // UC-001 BR-004: The number of persons is at least one.
        binder.forField(numberOfPersons)
            .asRequired("Number of persons is required.")
            .withValidator(persons -> persons >= 1, "Number of persons must be at least 1 (BR-004).")
            .bind("numberOfPersons");

        arrivalDate.addValueChangeListener(event -> {
            if (!departureDate.isEmpty()) {
                departureBinding.validate();
            }
        });
    }

    private boolean isInReservationWindow(LocalDate arrival) {
        LocalDate today = LocalDate.now(clock);
        return !arrival.isBefore(today) && !arrival.isAfter(today.plusDays(RESERVATION_WINDOW_DAYS));
    }

    private void search() {
        clearResult();
        SearchAvailableRoomTypes criteria;
        try {
            criteria = binder.writeRecord();
        }
        catch (ValidationException e) {
            return;
        }
        try {
            List<RoomTypeOffer> offers = roomTypeService.searchAvailable(criteria);
            grid.setItems(offers);
            grid.setVisible(true);
        }
        catch (InvalidSearchCriteriaException e) {
            showViolations(e.getViolations());
        }
        catch (NoRoomTypeAccommodatesException | NoRoomTypeAvailableException e) {
            Notification notification = Notification.show(e.getMessage(), 5000, Notification.Position.MIDDLE);
            notification.addThemeVariants(NotificationVariant.ERROR);
        }
    }

    private void showViolations(List<SearchCriterionViolation> violations) {
        for (SearchCriterionViolation violation : violations) {
            switch (violation.criterion()) {
                case ARRIVAL_DATE -> addError(arrivalDate, violation.message());
                case DEPARTURE_DATE -> addError(departureDate, violation.message());
                case NUMBER_OF_PERSONS -> addError(numberOfPersons, violation.message());
            }
        }
    }

    private static void addError(HasValidation field, String message) {
        field.setErrorMessage(field.isInvalid() ? field.getErrorMessage() + " " + message : message);
        field.setInvalid(true);
    }

    private void clearResult() {
        grid.setItems(List.of());
        grid.setVisible(false);
    }

    private static String formatPrice(BigDecimal price) {
        return "CHF " + price.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

}
