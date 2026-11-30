# Use Case: Search Available Room Types

## Overview

**Use Case ID:** UC-001  
**Use Case Name:** Search Available Room Types  
**Primary Actor:** Guest  
**Goal:** The guest sees which room types are available for the stay and number of persons, with their price, so that they can choose a room type that fits the stay.  
**Trigger:** A guest asks for the room types available for a stay  
**Status:** Approved  

**Requirements:** [FR-001, NFR-001, NFR-003, NFR-008, NFR-009](../requirements.md)

## Preconditions

- At least one active room type with active rooms is configured.

## Main Success Scenario

1. Guest opens the search for available room types.
2. System asks for the arrival date, the departure date, and the number of persons.
3. Guest enters the arrival date, the departure date, and the number of persons and starts the search.
4. System checks that every search criterion is given and meets BR-001, BR-002, BR-003, and BR-004.
5. System determines the active room types that accommodate the number of persons (BR-004) and have a free room for every night of the stay (BR-005).
6. System displays the available room types with name, capacity, nightly price, and total price of the stay (BR-006), in the order of BR-007.

## Alternative Flows

### A1: Invalid Search Criteria

**Trigger:** A search criterion is missing, the departure date is not after the arrival date, the arrival date lies outside the reservation window, the stay has more than 30 nights, or the number of persons is less than one (step 4)  
**Flow:**

1. System displays a message at every criterion that is missing or not met, naming the criterion and the rule it breaks (BR-001, BR-002, BR-003, BR-004): "Arrival date is required.", "Departure date is required.", "Number of persons is required.", "Departure date must be after the arrival date (BR-001).", "Arrival date must be between today and 365 days from today (BR-002).", "A stay can have at most 30 nights; longer stays are reserved at the reception (BR-003).", or "Number of persons must be at least 1 (BR-004)."
2. Use case continues at step 3.

### A2: No Room Type Accommodates the Number of Persons

**Trigger:** The number of persons exceeds the capacity of every active room type (step 5)  
**Flow:**

1. System displays the message "No room type accommodates N persons. The largest room type accommodates M persons.", where N is the number of persons and M the largest capacity of the active room types.
2. Guest changes the search criteria, or ends the search.
3. Use case continues at step 3, or the use case ends.

### A3: No Room Type Available

**Trigger:** No room type that accommodates the number of persons has a free room for every night of the stay (step 5)  
**Flow:**

1. System displays the message "No room type is available for this stay."
2. Guest changes the search criteria, or ends the search.
3. Use case continues at step 3, or the use case ends.

## Postconditions

### Success Postconditions

- The guest sees every active room type that accommodates the number of persons and has a free room for every night of the stay, each with its nightly price and the total price of the stay, ordered by nightly price.

### Failure Postconditions

_None — the use case changes no data._

## Business Rules

### BR-001: Valid Date Range

The departure date must be after the arrival date; a stay has at least one night. The nights of a stay are the nights from the arrival date up to the night before the departure date.

### BR-002: Reservation Window

The arrival date must be today or later and at most 365 days after today. Today is a valid arrival date. Today is the current date at the location of the hotel, in the time zone Europe/Zurich.

### BR-003: Maximum Stay

A stay searched online has at most 30 nights. Longer stays are reserved at the reception.

### BR-004: Capacity

The number of persons is at least one. A room type accommodates the number of persons when its capacity is equal to or greater than the number of persons. Only active room types are offered.

### BR-005: Availability

A room type has a free room for a night when the number of its reservations with reservation status Reserved or Checked In that include the night is less than the number of its active rooms. Rooms with room status Out of Service count as active rooms.

### BR-006: Total Price

The total price of the stay is the number of nights multiplied by the current nightly price of the room type.

### BR-007: Result Order

The available room types are listed by nightly price, lowest first; room types with the same nightly price are listed by name in alphabetical order.
