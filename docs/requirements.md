# Requirements

Requirements catalog of the hotel reservation system for a small hotel with ten rooms, derived from
[vision.md](vision.md). Domain terms are defined in [glossary.md](glossary.md).

**Scope of this release:** online reservation by guests, reservations and check-in/check-out at the reception, room
cleaning by housekeeping, and administration and reporting by the manager. Payment is out of scope: the system
calculates the total price and produces the invoice, the guest pays at the hotel outside the system.

## Functional Requirements

| ID     | Title                       | User Story                                                                                                                                                                      | Priority | Status |
|--------|-----------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------|--------|
| FR-001 | Search Available Room Types | As a guest, I want to search the room types available for an arrival date, a departure date, and a number of persons so that I can choose a room that fits my stay.              | High     | Open   |
| FR-002 | Reserve Room Online         | As a guest, I want to reserve a room type for a date range by entering my name and email address so that a room is held for my stay without contacting the hotel.               | High     | Open   |
| FR-003 | Show Reservation Confirmation | As a guest, I want to see a confirmation with my reservation number and the total price after reserving so that I have proof of my reservation and know the cost of my stay. | High     | Open   |
| FR-004 | View Own Reservation        | As a guest, I want to look up my reservation with my reservation number and email address so that I can check its dates, room type, and total price without a user account.     | Medium   | Open   |
| FR-005 | Cancel Own Reservation      | As a guest, I want to cancel my reservation with my reservation number and email address so that the room is released when I cannot come.                                       | Medium   | Open   |
| FR-006 | Create Reservation at Reception | As a receptionist, I want to create a reservation for a guest who calls or walks in so that the hotel can sell rooms through every channel.                                 | High     | Open   |
| FR-007 | Search Reservations         | As a receptionist, I want to search reservations by guest name, reservation number, and arrival date so that I can find the reservation a guest asks about without browsing all reservations.        | High     | Open   |
| FR-008 | Change Reservation          | As a receptionist, I want to change the dates and the room type of a reservation so that I can handle a guest's change request without cancelling and reserving again.          | Medium   | Open   |
| FR-009 | Cancel Reservation          | As a receptionist, I want to cancel a reservation on behalf of a guest so that the room is available again for other guests.                                                    | High     | Open   |
| FR-010 | Check In Guest              | As a receptionist, I want to check in a guest and assign a clean room of the reserved room type so that the guest gets a room that is ready.                                     | High     | Open   |
| FR-011 | Check Out Guest             | As a receptionist, I want to check out a guest so that the room is marked as dirty and housekeeping knows it must be cleaned.                                                   | High     | Open   |
| FR-012 | Produce Invoice             | As a receptionist, I want to produce an invoice listing the nights, the nightly price, and the total at check-out so that the guest can pay at the reception.                     | High     | Open   |
| FR-013 | View Room Overview          | As a receptionist, I want to see for every room whether it is occupied today and its room status so that I know which rooms I can assign.                                       | High     | Open   |
| FR-014 | Mark No-Show                | As a receptionist, I want to mark a reservation as a no-show when the guest has not arrived by the end of the arrival day so that the room is available again.                 | Low      | Open   |
| FR-015 | View Rooms to Clean         | As a housekeeper, I want to see the list of dirty rooms with those having an arrival today first so that I clean the most urgent rooms first.                                    | High     | Open   |
| FR-016 | Mark Room as Clean          | As a housekeeper, I want to mark a room as clean after cleaning it so that the reception can assign it to the next guest.                                                       | High     | Open   |
| FR-017 | Mark Room Out of Service    | As a housekeeper, I want to mark a room as out of service and back in service so that a room with a defect is not assigned to a guest.                                          | Medium   | Open   |
| FR-018 | Manage Room Types           | As a manager, I want to create, change, and deactivate room types with name, capacity, and nightly price so that the offer and the prices match what the hotel currently charges.       | High     | Open   |
| FR-019 | Manage Rooms                | As a manager, I want to create, change, and deactivate rooms with room number and room type so that the system reflects the rooms the hotel actually has.                       | High     | Open   |
| FR-020 | Manage Staff Accounts       | As a manager, I want to create and deactivate staff accounts and assign each a role so that only current staff members can use the staff functions of their role.               | High     | Open   |
| FR-021 | View Occupancy Report       | As a manager, I want to see the occupancy rate per day and per month for a chosen period so that I can plan prices and staffing.                                                | Medium   | Open   |
| FR-022 | View Revenue Report         | As a manager, I want to see the revenue per month and per room type for a chosen period so that I can judge the business performance of the hotel.                             | Medium   | Open   |
| FR-023 | Sign In                     | As a staff member, I want to sign in with my username and password so that I can use the functions of my role and guests cannot.                                                | High     | Open   |

## Non-Functional Requirements

| ID      | Title              | Requirement                                                                                                                       | Category     | Priority | Status |
|---------|--------------------|-----------------------------------------------------------------------------------------------------------------------------------|--------------|----------|--------|
| NFR-001 | Response Time      | 95% of all page loads and searches must complete within 1 second, measured on the server with 20 concurrent users.                | Performance  | High     | Open   |
| NFR-002 | Concurrent Users   | The system must serve 50 concurrent user sessions (guests and staff members together) without exceeding the time of NFR-001.     | Scalability  | Medium   | Open   |
| NFR-003 | Availability       | The guest functions must be available 99% of the time per calendar month, excluding announced maintenance windows.                | Availability | Medium   | Open   |
| NFR-004 | Backup             | All data must be backed up daily, so that a restore loses at most 24 hours of data, and a restore must complete within 4 hours.   | Availability | Medium   | Open   |
| NFR-005 | Password Storage   | Passwords of staff accounts must be stored only as salted hashes with bcrypt or Argon2, never in plain text.                      | Security     | High     | Open   |
| NFR-006 | Role-Based Access  | Every staff function must be accessible only to a signed-in staff member whose role grants it; every other access is denied.      | Security     | High     | Open   |
| NFR-007 | Transport Encryption | All traffic between browser and server must use HTTPS with TLS 1.2 or higher.                                                   | Security     | High     | Open   |
| NFR-008 | Accessibility      | The guest views must conform to WCAG 2.1 level AA.                                                                                | Usability    | Medium   | Open   |
| NFR-009 | Mobile Use         | The guest views must be fully usable without horizontal scrolling on screens from 360 pixels wide.                                | Usability    | Medium   | Open   |

## Constraints

| ID    | Title                  | Constraint                                                                                                                      | Category   | Source                 | Priority | Status |
|-------|------------------------|---------------------------------------------------------------------------------------------------------------------------------|------------|------------------------|----------|--------|
| C-001 | Runtime Platform       | The application must run on Java 25 LTS.                                                                                        | Technical  |                        | High     | Open   |
| C-002 | Application Framework  | The application must be built with Spring Boot 4 and Vaadin Flow 25 as a single deployable application.                          | Technical  |                        | High     | Open   |
| C-003 | Browser Support        | The UI must support the latest two versions of Chrome, Firefox, Safari, and Edge.                                               | Technical  |                        | High     | Open   |
| C-004 | No External Systems    | The system must not depend on any external system in this release (no payment provider, email service, or channel manager).     | Technical  |                        | High     | Open   |
| C-005 | Single Property        | The system must serve one hotel with up to 10 rooms; several hotels are out of scope.                                            | Business   |                        | High     | Open   |
| C-006 | No Payment Processing  | The system must neither process payments nor store payment card data.                                                           | Business   |                        | High     | Open   |
| C-007 | Data Protection        | Personal data of guests must be processed only for the purpose of their reservation and stay and not disclosed to third parties. | Regulatory | FADP (SR 235.1) Art. 6 | High     | Open   |
