# Use Case: Reserve Room Online

## Overview

**Use Case ID:** UC-002  
**Use Case Name:** Reserve Room Online  
**Primary Actor:** Guest  
**Goal:** The guest holds a reservation for an available room type for the stay and knows its reservation number and total price, without contacting the hotel.  
**Trigger:** A guest decides to reserve a room type for a stay  
**Status:** Tested  

**Requirements:** [FR-002, FR-003, NFR-001, NFR-003, NFR-008, NFR-009, C-004, C-007](../requirements.md)

## Preconditions

- At least one active room type with active rooms is configured.

## Main Success Scenario

1. Guest searches the room types available for an arrival date, a departure date, and a number of persons (UC-001).
2. Guest selects one of the available room types.
3. System asks for the guest's first name, last name, and email address.
4. Guest enters the first name, the last name, and the email address.
5. System checks that every entry is given and meets BR-001.
6. System checks that the stay still meets the rules of the search (UC-001 BR-001 to BR-004) and that the selected room type is still active and accommodates the number of persons, and displays a summary of the reservation with room type, arrival date, departure date, number of persons, nightly price, and total price (BR-004).
7. Guest confirms the reservation.
8. System checks that the stay still meets the rules of the search (UC-001 BR-001 to BR-004) and that the selected room type still has a free room for every night of the stay (BR-005).
9. System records the guest (BR-002) and stores the reservation for the guest with reservation status Reserved, the nightly price, the total price, and a new reservation number (BR-003, BR-004).
10. System displays a confirmation with the reservation number, room type, arrival date, departure date, number of persons, and total price (BR-006).

## Alternative Flows

### A1: Invalid Guest Data

**Trigger:** The first name, the last name, or the email address is missing, too long, or the email address is not a valid email address (step 5)  
**Flow:**

1. System displays a message for every entry that is missing or not valid, naming the entry and the rule it breaks (BR-001): "First name is required.", "First name can have at most 100 characters (BR-001).", "Last name is required.", "Last name can have at most 100 characters (BR-001).", "Email address is required.", "Email address can have at most 255 characters (BR-001).", or "Email address must be a valid email address (BR-001)."
2. Use case continues at step 4.

### A2: Guest Does Not Confirm

**Trigger:** Guest goes back to change the room type or the stay, or ends the reservation, instead of entering the guest data (step 4) or instead of confirming (step 7)  
**Flow:**

1. Guest returns to the available room types of the search, or ends the reservation.
2. Use case continues at step 1, or the use case ends.

### A3: Room Type No Longer Available

**Trigger:** The selected room type is no longer active or no longer accommodates the number of persons (step 6), or another reservation has taken the last free room of the selected room type for a night of the stay since the search (step 8)  
**Flow:**

1. System displays the message "The room type R is no longer available for this stay.", where R is the name of the selected room type.
2. System determines and displays the room types available for the same stay and number of persons again (UC-001).
3. Use case continues at step 2.

### A4: Stay No Longer Meets the Rules of the Search

**Trigger:** The stay no longer meets UC-001 BR-001, BR-002, BR-003, or BR-004, for example because the arrival date has passed since the search (step 6 or step 8)  
**Flow:**

1. System displays the search for available room types with the arrival date, departure date, and number of persons of the stay, and the message of UC-001 A1 at every criterion that is no longer met.
2. Use case continues at step 1.

## Postconditions

### Success Postconditions

- A reservation with reservation status Reserved exists for the selected room type, the arrival date, the departure date, and the number of persons, with a unique reservation number, the nightly price of the room type at the time of reserving, and the total price.
- The reservation belongs to the guest with the entered email address, and that guest carries the entered first name and last name.
- The guest has seen the confirmation with the reservation number and the total price.

### Failure Postconditions

- No reservation is created, and no guest is created or changed.
- No room type holds more reservations with reservation status Reserved or Checked In for a night than it has active rooms.

## Business Rules

### BR-001: Guest Data

The first name and the last name are required and have at most 100 characters each. The email address is required for an online reservation, has at most 255 characters, and must be a valid email address.

### BR-002: Returning Guest

The email address identifies the guest. Email addresses are compared without regard to upper and lower case. When a guest with the entered email address already exists, the reservation belongs to that guest, and the guest's first name and last name are replaced by the entered ones. Otherwise a new guest is recorded with the entered first name, last name, and email address.

### BR-003: Reservation Number

The system assigns every reservation a reservation number that is unique among all reservations and is never reused, also not after a cancellation. Reservation numbers are assigned in ascending order and have seven digits, padded with leading zeros, such as 0000042.

### BR-004: Price at Reserving

The reservation keeps the nightly price of the room type at the moment the guest confirms the reservation. The total price is the number of nights multiplied by that nightly price (UC-001 BR-001, UC-001 BR-006). A change of the nightly price between the summary (step 6) and the confirmation is not detected and not shown to the guest. A later change of the room type's nightly price does not change the reservation.

### BR-005: Availability at Confirmation

The reservation is stored only when the selected room type has a free room for every night of the stay at the moment the guest confirms, as UC-001 BR-005 defines it. Of two guests who confirm the last free room of a room type for the same night, only one receives the reservation.

### BR-006: Confirmation on Screen

The confirmation is shown to the guest on screen only; the system sends no email (C-004).
