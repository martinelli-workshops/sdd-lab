# Test Case: Room Reserved

## Overview

**ID:** TC-001  
**Goal:** A new guest searches the room types available for a stay, reserves one of them online, and receives a reservation number — verifying that the reservation takes the room type's last free room for the stay.  
**Priority:** Critical  
**Status:** Approved  
**Process:** [BP-001 Online Room Reservation](../processes/BP-001-online-room-reservation.bpmn) — Stay wanted online → UC-001 Search Available Room Types → Room type available? yes → UC-002 Reserve Room Online → Room reserved

## Roles

- Guest (searches the available room types and reserves one online)

## Preconditions

- Today is fixed at 2027-06-01 (Europe/Zurich), so the stay 2027-09-01 to 2027-09-03 lies inside the reservation window.
- Room types "Twin" (capacity 2, 180.00, one active room), "Double" (capacity 2, 180.00, one active room, reserved for the nights 2027-09-01 and 2027-09-02), and "Family" (capacity 4, 250.00, one active room, free in September 2027) exist (test data `src/test/resources/db/migration/R__uc001_search_available_room_types.sql`).
- The reservations of "Twin" for the nights 2027-09-01 and 2027-09-02 are Cancelled, Checked Out, or No Show only, so "Twin" has a free room for the stay (same test data); this forces the decision "Room type available?" to "yes".
- No guest with the email address "clara.weber@example.com" exists.

## Flow

| Step | Name                           | Description                                                                                                                                                         | Test Data                              | Use Case                                                    |
|------|--------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------|-------------------------------------------------------------|
| 1    | Search available room types    | The guest opens the search for available room types, enters the stay and the number of persons, and starts the search                                               | 2027-09-01, 2027-09-03, 2              | [UC-001](../use_cases/UC-001-search-available-room-types.md) |
| 2    | Verify room types offered      | The result lists "Twin" (nightly price 180.00, total 360.00) before "Family" (nightly price 250.00, total 500.00); "Double" is not listed                            | -                                      | -                                                           |
| 3    | Select room type               | The guest selects "Twin" from the result of step 1; the system asks for the guest's data                                                                            | Twin                                   | [UC-002](../use_cases/UC-002-reserve-room-online.md)        |
| 4    | Enter guest data               | The guest enters first name, last name, and email address                                                                                                           | Clara, Weber, clara.weber@example.com  | [UC-002](../use_cases/UC-002-reserve-room-online.md)        |
| 5    | Verify reservation summary     | The summary shows Twin, 2027-09-01, 2027-09-03, 2 persons, nightly price 180.00, and total price 360.00 — the stay and price carried over from the search in step 1 | -                                      | -                                                           |
| 6    | Confirm reservation            | The guest confirms the reservation                                                                                                                                  | -                                      | [UC-002](../use_cases/UC-002-reserve-room-online.md)        |
| 7    | Verify reservation confirmed   | The confirmation shows a reservation number, Twin, 2027-09-01, 2027-09-03, 2 persons, and total price 360.00                                                        | -                                      | -                                                           |

## Validation

1. **Reservation number**: The confirmation of step 7 shows a non-empty reservation number.
2. **Last free room taken**: A new search for 2027-09-01 to 2027-09-03 and 2 persons lists "Family" only; "Twin" is no longer available, because the reservation of step 6 occupies its only room.

## Postconditions

- One guest "Clara Weber" with the email address "clara.weber@example.com" exists.
- One reservation with reservation status Reserved exists for that guest: Twin, 2027-09-01 to 2027-09-03, 2 persons, nightly price 180.00, total price 360.00, with the reservation number shown in step 7.
- The reservation must be deleted before the guest it belongs to; the seeded room types, rooms, guests, and reservations remain untouched.
