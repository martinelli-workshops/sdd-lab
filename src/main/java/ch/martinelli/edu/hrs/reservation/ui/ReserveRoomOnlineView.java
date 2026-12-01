package ch.martinelli.edu.hrs.reservation.ui;

import ch.martinelli.edu.hrs.reservation.domain.GuestData;
import ch.martinelli.edu.hrs.reservation.domain.GuestDataViolation;
import ch.martinelli.edu.hrs.reservation.domain.InvalidGuestDataException;
import ch.martinelli.edu.hrs.reservation.domain.ReservationConfirmation;
import ch.martinelli.edu.hrs.reservation.domain.ReservationService;
import ch.martinelli.edu.hrs.reservation.domain.ReservationSummary;
import ch.martinelli.edu.hrs.reservation.domain.ReserveRoomOnline;
import ch.martinelli.edu.hrs.reservation.domain.RoomTypeNoLongerAvailableException;
import ch.martinelli.edu.hrs.roomtype.domain.InvalidSearchCriteriaException;
import ch.martinelli.edu.hrs.roomtype.domain.SearchAvailableRoomTypes;
import ch.martinelli.edu.hrs.roomtype.ui.SearchAvailableRoomTypesView;
import ch.martinelli.edu.hrs.roomtype.ui.StayParameters;
import com.vaadin.flow.component.HasValidation;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.DescriptionList;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.binder.ValidationException;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** UC-002 Reserve Room Online. */
@Route("reserve")
@PageTitle("Reserve Room Online")
public class ReserveRoomOnlineView extends VerticalLayout implements BeforeEnterObserver {

    private static final int MAX_NAME_LENGTH = 100;

    private static final int MAX_EMAIL_LENGTH = 255;

    /** The email format of the service and the guest table's check constraint. */
    private static final String EMAIL_FORMAT = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+";

    private static final Pattern EMAIL_PATTERN = Pattern.compile(EMAIL_FORMAT);

    private static final String FIRST_NAME_REQUIRED = "First name is required.";

    private static final String FIRST_NAME_TOO_LONG = "First name can have at most 100 characters (BR-001).";

    private static final String LAST_NAME_REQUIRED = "Last name is required.";

    private static final String LAST_NAME_TOO_LONG = "Last name can have at most 100 characters (BR-001).";

    private static final String EMAIL_REQUIRED = "Email address is required.";

    private static final String EMAIL_TOO_LONG = "Email address can have at most 255 characters (BR-001).";

    private static final String EMAIL_NOT_VALID = "Email address must be a valid email address (BR-001).";

    private final transient ReservationService reservationService;

    private final TextField firstName = new TextField("First Name");

    private final TextField lastName = new TextField("Last Name");

    private final EmailField email = new EmailField("Email Address");

    private final Binder<GuestData> binder = new Binder<>(GuestData.class);

    private final VerticalLayout guestSection = new VerticalLayout();

    private final VerticalLayout summarySection = new VerticalLayout();

    private final VerticalLayout confirmationSection = new VerticalLayout();

    private long roomTypeId;

    private SearchAvailableRoomTypes stay;

    private GuestData guest;

    public ReserveRoomOnlineView(ReservationService reservationService) {
        this.reservationService = reservationService;
        setMaxWidth("60rem");

        restrictGuestData();
        bindGuestData();

        FormLayout form = new FormLayout(firstName, lastName, email);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("30em", 3));

        Button next = new Button("Continue", event -> summarize());
        next.addThemeVariants(ButtonVariant.PRIMARY);
        guestSection.setPadding(false);
        guestSection.add(new H2("Guest"), form, actions(next));

        summarySection.setPadding(false);
        summarySection.setVisible(false);
        confirmationSection.setPadding(false);
        confirmationSection.setVisible(false);

        add(new H1("Reserve Room Online"), guestSection, summarySection, confirmationSection);
    }

    /**
     * UC-002 step 2: takes the selected room type and the stay of the search from the query
     * parameters; without them the guest starts with the search.
     */
    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        var parameters = event.getLocation().getQueryParameters();
        Optional<Long> selectedRoomType = StayParameters.roomTypeId(parameters);
        Optional<SearchAvailableRoomTypes> searchedStay = StayParameters.stay(parameters);
        if (selectedRoomType.isEmpty() || searchedStay.isEmpty()) {
            event.forwardTo(SearchAvailableRoomTypesView.class);
            return;
        }
        roomTypeId = selectedRoomType.get();
        stay = searchedStay.get();
    }

    /**
     * ADR-002: restricts the fields to the lengths BR-001 allows, with the messages of the service
     * when a value breaks a rule (A1).
     */
    private void restrictGuestData() {
        // UC-002 BR-001: First and last name are required, at most 100 characters.
        firstName.setRequiredIndicatorVisible(true);
        firstName.setMaxLength(MAX_NAME_LENGTH);
        firstName.setI18n(new TextField.TextFieldI18n()
            .setRequiredErrorMessage(FIRST_NAME_REQUIRED)
            .setMaxLengthErrorMessage(FIRST_NAME_TOO_LONG));
        lastName.setRequiredIndicatorVisible(true);
        lastName.setMaxLength(MAX_NAME_LENGTH);
        lastName.setI18n(new TextField.TextFieldI18n()
            .setRequiredErrorMessage(LAST_NAME_REQUIRED)
            .setMaxLengthErrorMessage(LAST_NAME_TOO_LONG));

        // UC-002 BR-001: The email is required, has at most 255 characters, and is valid.
        email.setRequiredIndicatorVisible(true);
        email.setMaxLength(MAX_EMAIL_LENGTH);
        email.setPattern(EMAIL_FORMAT);
        email.setI18n(new EmailField.EmailFieldI18n()
            .setRequiredErrorMessage(EMAIL_REQUIRED)
            .setMaxLengthErrorMessage(EMAIL_TOO_LONG)
            .setPatternErrorMessage(EMAIL_NOT_VALID));
    }

    /**
     * ADR-002: checks the guest data in the form, with the messages of the service (A1).
     */
    private void bindGuestData() {
        // UC-002 BR-001: The first name is required and has at most 100 characters.
        binder.forField(firstName)
            .asRequired(FIRST_NAME_REQUIRED)
            .withValidator(value -> !value.isBlank(), FIRST_NAME_REQUIRED)
            .withValidator(value -> value.length() <= MAX_NAME_LENGTH, FIRST_NAME_TOO_LONG)
            .bind("firstName");

        // UC-002 BR-001: The last name is required and has at most 100 characters.
        binder.forField(lastName)
            .asRequired(LAST_NAME_REQUIRED)
            .withValidator(value -> !value.isBlank(), LAST_NAME_REQUIRED)
            .withValidator(value -> value.length() <= MAX_NAME_LENGTH, LAST_NAME_TOO_LONG)
            .bind("lastName");

        // UC-002 BR-001: The email is required, has at most 255 characters, and is valid.
        binder.forField(email)
            .asRequired(EMAIL_REQUIRED)
            .withValidator(value -> !value.isBlank(), EMAIL_REQUIRED)
            .withValidator(value -> value.length() <= MAX_EMAIL_LENGTH, EMAIL_TOO_LONG)
            .withValidator(value -> EMAIL_PATTERN.matcher(value).matches(), EMAIL_NOT_VALID)
            .bind("email");
    }

    /**
     * UC-002 steps 4–6: checks the guest data and shows the summary; A1 marks every entry that
     * is missing or not valid.
     */
    private void summarize() {
        GuestData entered;
        try {
            entered = binder.writeRecord();
        }
        catch (ValidationException e) {
            return;
        }
        try {
            ReservationSummary summary = reservationService
                .summarize(new ReserveRoomOnline(roomTypeId, stay, entered));
            guest = entered;
            showSummary(summary);
        }
        catch (InvalidGuestDataException e) {
            showViolations(e.getViolations());
        }
        catch (RoomTypeNoLongerAvailableException e) {
            roomTypeNoLongerAvailable(e.getMessage());
        }
        catch (InvalidSearchCriteriaException e) {
            backToSearch();
        }
    }

    private void showSummary(ReservationSummary summary) {
        Button confirm = new Button("Confirm Reservation", event -> confirm());
        confirm.addThemeVariants(ButtonVariant.PRIMARY);

        summarySection.removeAll();
        summarySection.add(new H2("Summary"),
                details("summary",
                        "Room Type", summary.roomTypeName(),
                        "Arrival Date", summary.arrivalDate().toString(),
                        "Departure Date", summary.departureDate().toString(),
                        "Number of Persons", Integer.toString(summary.numberOfPersons()),
                        "Nightly Price", formatPrice(summary.nightlyPrice()),
                        "Total Price", formatPrice(summary.totalPrice())),
                actions(confirm));
        guestSection.setVisible(false);
        summarySection.setVisible(true);
    }

    /**
     * UC-002 steps 7–10: stores the reservation and shows the confirmation; A3 returns to the
     * room types available for the same stay.
     */
    private void confirm() {
        try {
            ReservationConfirmation confirmation = reservationService
                .reserve(new ReserveRoomOnline(roomTypeId, stay, guest));
            showConfirmation(confirmation);
        }
        catch (InvalidGuestDataException e) {
            summarySection.setVisible(false);
            guestSection.setVisible(true);
            showViolations(e.getViolations());
        }
        catch (RoomTypeNoLongerAvailableException e) {
            roomTypeNoLongerAvailable(e.getMessage());
        }
        catch (InvalidSearchCriteriaException e) {
            backToSearch();
        }
    }

    // UC-002 BR-006: The confirmation is shown on screen only.
    private void showConfirmation(ReservationConfirmation confirmation) {
        confirmationSection.removeAll();
        confirmationSection.add(new H2("Reservation Confirmed"),
                details("confirmation",
                        "Reservation Number", confirmation.reservationNumber(),
                        "Room Type", confirmation.roomTypeName(),
                        "Arrival Date", confirmation.arrivalDate().toString(),
                        "Departure Date", confirmation.departureDate().toString(),
                        "Number of Persons", Integer.toString(confirmation.numberOfPersons()),
                        "Total Price", formatPrice(confirmation.totalPrice())));
        summarySection.setVisible(false);
        confirmationSection.setVisible(true);
    }

    /**
     * UC-002 A3: shows the message and displays the room types available for the same stay again.
     */
    private void roomTypeNoLongerAvailable(String message) {
        Notification notification = Notification.show(message, 5000, Notification.Position.MIDDLE);
        notification.addThemeVariants(NotificationVariant.ERROR);
        backToSearch();
    }

    /**
     * UC-002 A2: returns to the available room types of the search.
     */
    private void backToSearch() {
        UI.getCurrent().navigate(SearchAvailableRoomTypesView.class, StayParameters.of(stay));
    }

    /**
     * UC-002 A2: ends the reservation.
     */
    private void cancel() {
        UI.getCurrent().navigate(SearchAvailableRoomTypesView.class);
    }

    private HorizontalLayout actions(Button primary) {
        Button back = new Button("Back", event -> backToSearch());
        Button cancel = new Button("Cancel", event -> cancel());
        cancel.addThemeVariants(ButtonVariant.TERTIARY);
        HorizontalLayout actions = new HorizontalLayout(primary, back, cancel);
        actions.setWrap(true);
        actions.setAlignItems(FlexComponent.Alignment.BASELINE);
        return actions;
    }

    private static Div details(String id, String... termsAndDescriptions) {
        DescriptionList list = new DescriptionList();
        for (int i = 0; i < termsAndDescriptions.length; i += 2) {
            list.add(new DescriptionList.Term(termsAndDescriptions[i]),
                    new DescriptionList.Description(termsAndDescriptions[i + 1]));
        }
        Div wrapper = new Div(list);
        wrapper.setId(id);
        return wrapper;
    }

    private void showViolations(List<GuestDataViolation> violations) {
        for (GuestDataViolation violation : violations) {
            switch (violation.entry()) {
                case FIRST_NAME -> addError(firstName, violation.message());
                case LAST_NAME -> addError(lastName, violation.message());
                case EMAIL -> addError(email, violation.message());
            }
        }
    }

    private static void addError(HasValidation field, String message) {
        field.setErrorMessage(field.isInvalid() ? field.getErrorMessage() + " " + message : message);
        field.setInvalid(true);
    }

    private static String formatPrice(BigDecimal price) {
        return "CHF " + price.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

}
