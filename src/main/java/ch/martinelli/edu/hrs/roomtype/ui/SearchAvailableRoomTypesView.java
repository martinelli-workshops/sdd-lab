package ch.martinelli.edu.hrs.roomtype.ui;

import ch.martinelli.edu.hrs.reservation.ui.ReserveRoomOnlineView;
import ch.martinelli.edu.hrs.roomtype.domain.InvalidSearchCriteriaException;
import ch.martinelli.edu.hrs.roomtype.domain.NoRoomTypeAccommodatesException;
import ch.martinelli.edu.hrs.roomtype.domain.NoRoomTypeAvailableException;
import ch.martinelli.edu.hrs.roomtype.domain.RoomTypeOffer;
import ch.martinelli.edu.hrs.roomtype.domain.RoomTypeService;
import ch.martinelli.edu.hrs.roomtype.domain.SearchAvailableRoomTypes;
import ch.martinelli.edu.hrs.roomtype.domain.SearchCriterionViolation;
import com.vaadin.flow.component.HasValidation;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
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
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * UC-001 Search Available Room Types. UC-002 steps 1–2: the guest selects an available room
 * type to reserve; A2 and A3 return here with the stay of the search.
 */
@Route("")
@PageTitle("Search Available Room Types")
public class SearchAvailableRoomTypesView extends VerticalLayout implements BeforeEnterObserver {

    private static final int RESERVATION_WINDOW_DAYS = 365;

    private static final int MAX_NIGHTS = 30;

    private static final String ARRIVAL_OUTSIDE_WINDOW =
            "Arrival date must be between today and 365 days from today (BR-002).";

    private static final String DEPARTURE_NOT_AFTER_ARRIVAL =
            "Departure date must be after the arrival date (BR-001).";

    private static final String STAY_TOO_LONG =
            "A stay can have at most 30 nights; longer stays are reserved at the reception (BR-003).";

    private static final String TOO_FEW_PERSONS =
            "Number of persons must be at least 1 (BR-004).";

    private final transient RoomTypeService roomTypeService;

    private final transient Clock clock;

    private final DatePicker arrivalDate = new DatePicker("Arrival Date");

    private final DatePicker departureDate = new DatePicker("Departure Date");

    private final IntegerField numberOfPersons = new IntegerField("Number of Persons");

    private final Grid<RoomTypeOffer> grid = new Grid<>(RoomTypeOffer.class, false);

    private final Binder<SearchAvailableRoomTypes> binder = new Binder<>(SearchAvailableRoomTypes.class);

    private SearchAvailableRoomTypes lastSearch;

    public SearchAvailableRoomTypesView(RoomTypeService roomTypeService, Clock clock) {
        this.roomTypeService = roomTypeService;
        this.clock = clock;
        setMaxWidth("60rem");

        arrivalDate.setRequiredIndicatorVisible(true);
        departureDate.setRequiredIndicatorVisible(true);
        numberOfPersons.setRequiredIndicatorVisible(true);
        numberOfPersons.setStepButtonsVisible(true);
        restrictSearchCriteria();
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
        grid.addComponentColumn(this::reserveButton).setKey("reserve").setAutoWidth(true).setFlexGrow(0);
        grid.addThemeVariants(GridVariant.WRAP_CELL_CONTENT);
        grid.setAllRowsVisible(true);
        grid.setVisible(false);

        add(new H1("Search Available Room Types"), form, search, grid);
    }

    /**
     * UC-002 A2, A3: a search handed over as query parameters is filled in and run again.
     */
    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        StayParameters.stay(event.getLocation().getQueryParameters()).ifPresent(stay -> {
            arrivalDate.setValue(stay.arrivalDate());
            departureDate.setValue(stay.departureDate());
            numberOfPersons.setValue(stay.numberOfPersons());
            search();
        });
    }

    /**
     * UC-002 step 2: the guest selects the room type to reserve for the searched stay.
     */
    private Button reserveButton(RoomTypeOffer offer) {
        Button reserve = new Button("Reserve", event -> UI.getCurrent()
            .navigate(ReserveRoomOnlineView.class, StayParameters.of(lastSearch, offer.id())));
        reserve.setAriaLabel("Reserve " + offer.name());
        return reserve;
    }

    /**
     * ADR-002: restricts the date pickers and the number field to the values the rules allow,
     * with the messages of the service when a typed value is outside the limits (A1).
     */
    private void restrictSearchCriteria() {
        LocalDate today = LocalDate.now(clock);

        // UC-001 BR-002: Arrival is today or later and at most 365 days after today.
        arrivalDate.setMin(today);
        arrivalDate.setMax(today.plusDays(RESERVATION_WINDOW_DAYS));
        arrivalDate.setI18n(new DatePicker.DatePickerI18n()
            .setMinErrorMessage(ARRIVAL_OUTSIDE_WINDOW)
            .setMaxErrorMessage(ARRIVAL_OUTSIDE_WINDOW));

        departureDate.setI18n(new DatePicker.DatePickerI18n()
            .setMinErrorMessage(DEPARTURE_NOT_AFTER_ARRIVAL)
            .setMaxErrorMessage(STAY_TOO_LONG));
        restrictDepartureDate(arrivalDate.getValue());

        // UC-001 BR-004: The number of persons is at least one.
        numberOfPersons.setMin(1);
        numberOfPersons.setI18n(new IntegerField.IntegerFieldI18n()
            .setMinErrorMessage(TOO_FEW_PERSONS));
    }

    // UC-001 BR-001: The departure date must be after the arrival date.
    // UC-001 BR-003: A stay searched online has at most 30 nights.
    private void restrictDepartureDate(LocalDate arrival) {
        LocalDate earliestArrival = arrival != null ? arrival : LocalDate.now(clock);
        LocalDate latestArrival = arrival != null ? arrival
                : LocalDate.now(clock).plusDays(RESERVATION_WINDOW_DAYS);
        departureDate.setMin(earliestArrival.plusDays(1));
        departureDate.setMax(latestArrival.plusDays(MAX_NIGHTS));
    }

    /**
     * ADR-002: checks the search criteria in the form, with the messages of the service (A1).
     */
    private void bindSearchCriteria() {
        // UC-001 BR-002: Arrival is today or later and at most 365 days after today.
        binder.forField(arrivalDate)
            .asRequired("Arrival date is required.")
            .withValidator(this::isInReservationWindow, ARRIVAL_OUTSIDE_WINDOW)
            .bind("arrivalDate");

        // UC-001 BR-001: The departure date must be after the arrival date.
        // UC-001 BR-003: A stay searched online has at most 30 nights.
        var departureBinding = binder.forField(departureDate)
            .asRequired("Departure date is required.")
            .withValidator(departure -> arrivalDate.isEmpty() || departure.isAfter(arrivalDate.getValue()),
                    DEPARTURE_NOT_AFTER_ARRIVAL)
            .withValidator(departure -> arrivalDate.isEmpty()
                    || ChronoUnit.DAYS.between(arrivalDate.getValue(), departure) <= MAX_NIGHTS,
                    STAY_TOO_LONG)
            .bind("departureDate");

        // UC-001 BR-004: The number of persons is at least one.
        binder.forField(numberOfPersons)
            .asRequired("Number of persons is required.")
            .withValidator(persons -> persons >= 1, TOO_FEW_PERSONS)
            .bind("numberOfPersons");

        arrivalDate.addValueChangeListener(event -> {
            restrictDepartureDate(event.getValue());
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
            lastSearch = criteria;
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
