# Test Case: No Room Available

## Overview

**ID:** TC-002  
**Goal:** A guest searches the room types for a stay on which every room type that accommodates the number of persons is fully booked — verifying that the journey ends without a reservation.  
**Priority:** Medium  
**Status:** Approved  
**Process:** [BP-001 Online Room Reservation](../processes/BP-001-online-room-reservation.bpmn) — Stay wanted online → UC-001 Search Available Room Types → Room type available? no → No room available

## Roles

- Guest (searches the available room types)

## Preconditions

- Today is fixed at 2027-06-01 (Europe/Zurich), so the stay 2027-08-10 to 2027-08-12 lies inside the reservation window.
- "Family" (capacity 4, one active room) is the only active room type that accommodates 4 persons, and its room is reserved for the nights 2027-08-10 and 2027-08-11; the larger "Suite" is inactive (test data `src/test/resources/db/migration/R__uc001_search_available_room_types.sql`). This forces the decision "Room type available?" to "no".

## Flow

| Step | Name                         | Description                                                                                                            | Test Data                 | Use Case                                                    |
|------|------------------------------|------------------------------------------------------------------------------------------------------------------------|---------------------------|-------------------------------------------------------------|
| 1    | Search available room types  | The guest opens the search for available room types, enters the stay and the number of persons, and starts the search  | 2027-08-10, 2027-08-12, 4 | [UC-001](../use_cases/UC-001-search-available-room-types.md) |
| 2    | Verify no room available     | The system shows the message "No room type is available for this stay." and lists no room type to select              | -                         | -                                                           |

## Validation

1. **No room type to reserve**: After the search, no room type is offered, so the guest cannot start a reservation for the stay.
2. **No reservation created**: A new search for 2027-08-10 to 2027-08-12 and 4 persons shows the same message; the journey left the availability unchanged.

## Postconditions

- The journey creates and changes no data; the seeded room types, rooms, guests, and reservations remain untouched.
