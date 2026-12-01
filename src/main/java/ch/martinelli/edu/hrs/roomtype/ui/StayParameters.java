package ch.martinelli.edu.hrs.roomtype.ui;

import ch.martinelli.edu.hrs.roomtype.domain.SearchAvailableRoomTypes;
import com.vaadin.flow.router.QueryParameters;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The stay of a search and the selected room type as query parameters, so that the search and
 * the online reservation can hand them to each other.
 */
public final class StayParameters {

    static final String ARRIVAL = "arrival";

    static final String DEPARTURE = "departure";

    static final String PERSONS = "persons";

    static final String ROOM_TYPE = "roomType";

    private StayParameters() {
    }

    /**
     * The query parameters of the stay.
     */
    public static QueryParameters of(SearchAvailableRoomTypes stay) {
        return QueryParameters.simple(map(stay));
    }

    /**
     * The query parameters of the stay and the selected room type.
     */
    public static QueryParameters of(SearchAvailableRoomTypes stay, long roomTypeId) {
        Map<String, String> parameters = map(stay);
        parameters.put(ROOM_TYPE, Long.toString(roomTypeId));
        return QueryParameters.simple(parameters);
    }

    /**
     * The stay of the query parameters, or empty when one of them is missing or malformed.
     */
    public static Optional<SearchAvailableRoomTypes> stay(QueryParameters parameters) {
        try {
            Optional<String> arrival = parameters.getSingleParameter(ARRIVAL);
            Optional<String> departure = parameters.getSingleParameter(DEPARTURE);
            Optional<String> persons = parameters.getSingleParameter(PERSONS);
            if (arrival.isEmpty() || departure.isEmpty() || persons.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(new SearchAvailableRoomTypes(LocalDate.parse(arrival.get()),
                    LocalDate.parse(departure.get()), Integer.valueOf(persons.get())));
        }
        catch (DateTimeParseException | NumberFormatException e) {
            return Optional.empty();
        }
    }

    /**
     * The selected room type of the query parameters, or empty when it is missing or malformed.
     */
    public static Optional<Long> roomTypeId(QueryParameters parameters) {
        try {
            return parameters.getSingleParameter(ROOM_TYPE).map(Long::valueOf);
        }
        catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static Map<String, String> map(SearchAvailableRoomTypes stay) {
        Map<String, String> parameters = new LinkedHashMap<>();
        parameters.put(ARRIVAL, stay.arrivalDate().toString());
        parameters.put(DEPARTURE, stay.departureDate().toString());
        parameters.put(PERSONS, stay.numberOfPersons().toString());
        return parameters;
    }

}
