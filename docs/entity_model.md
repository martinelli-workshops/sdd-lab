# Entity Model

## Entity Relationship Diagram

```mermaid
erDiagram
    ROOM_TYPE ||--o{ ROOM : "categorizes"
    ROOM_TYPE ||--o{ RESERVATION : "is reserved in"
    GUEST ||--o{ RESERVATION : "makes"
    ROOM |o--o{ RESERVATION : "is assigned to"
    RESERVATION ||--o| INVOICE : "is billed by"
```

### ROOM_TYPE

A class of rooms with the same name, capacity, and nightly price that guests reserve.

| Attribute     | Description                                          | Data Type | Length/Precision | Validation Rules                  |
|---------------|------------------------------------------------------|-----------|------------------|-----------------------------------|
| id            | Unique identifier                                    | Long      | 19               | Primary Key, Sequence             |
| name          | Name of the room type, such as Single or Double      | String    | 50               | Not Null, Unique                  |
| capacity      | Maximum number of persons the room type accommodates | Integer   | 10               | Not Null, Min: 1, Max: 10         |
| nightly_price | Current price of one night in CHF                    | Decimal   | 10,2             | Not Null, Min: 0, Max: 99999999.99 |
| active        | Whether the room type is offered; false when deactivated | Boolean | 1              | Not Null                          |

### ROOM

A physical hotel room with a unique room number that belongs to exactly one room type.

| Attribute    | Description                                     | Data Type | Length/Precision | Validation Rules                         |
|--------------|-------------------------------------------------|-----------|------------------|------------------------------------------|
| id           | Unique identifier                               | Long      | 19               | Primary Key, Sequence                    |
| room_number  | Number of the room as shown on the door         | String    | 10               | Not Null, Unique                         |
| room_type_id | Room type the room belongs to                   | Long      | 19               | Not Null, Foreign Key (ROOM_TYPE.id)     |
| room_status  | Cleaning condition of the room                  | String    | 20               | Not Null, Values: Clean, Dirty, Out of Service |
| active       | Whether the room exists; false when deactivated | Boolean   | 1                | Not Null                                 |

### GUEST

A person who reserves a room online or at the reception and stays at the hotel, without a user account.

| Attribute  | Description                                                    | Data Type | Length/Precision | Validation Rules                  |
|------------|----------------------------------------------------------------|-----------|------------------|-----------------------------------|
| id         | Unique identifier                                              | Long      | 19               | Primary Key, Sequence             |
| first_name | First name of the guest                                        | String    | 100              | Not Null                          |
| last_name  | Last name of the guest                                         | String    | 100              | Not Null                          |
| email      | Email address; may be missing for a guest served at reception  | String    | 255              | Optional, Unique, Format: Email   |

### RESERVATION

A guest's claim on one room of a room type for a date range, identified by a reservation number.

| Attribute          | Description                                                     | Data Type | Length/Precision | Validation Rules                                                 |
|--------------------|-----------------------------------------------------------------|-----------|------------------|------------------------------------------------------------------|
| id                 | Unique identifier                                               | Long      | 19               | Primary Key, Sequence                                            |
| reservation_number | Number the system assigns, used by the guest to look it up      | String    | 10               | Not Null, Unique                                                 |
| guest_id           | Guest who holds the reservation                                 | Long      | 19               | Not Null, Foreign Key (GUEST.id)                                 |
| room_type_id       | Reserved room type                                              | Long      | 19               | Not Null, Foreign Key (ROOM_TYPE.id)                             |
| room_id            | Room assigned at check-in                                       | Long      | 19               | Optional, Foreign Key (ROOM.id)                                  |
| arrival_date       | Date of arrival                                                 | Date      | -                | Not Null                                                         |
| departure_date     | Date of departure                                               | Date      | -                | Not Null                                                         |
| number_of_persons  | Number of persons staying                                       | Integer   | 10               | Not Null, Min: 1, Max: 10                                        |
| nightly_price      | Nightly price in CHF of the room type at the time of reserving  | Decimal   | 10,2             | Not Null, Min: 0, Max: 99999999.99                               |
| total_price        | Number of nights multiplied by the nightly price, in CHF        | Decimal   | 10,2             | Not Null, Min: 0, Max: 99999999.99                               |
| status             | Reservation status                                              | String    | 20               | Not Null, Values: Reserved, Checked In, Checked Out, Cancelled, No-Show |
| created_at         | Date and time the reservation was made                          | DateTime  | -                | Not Null                                                         |

#### Constraints

- The departure date must be after the arrival date.
- The number of persons must not exceed the capacity of the reserved room type.
- The total price equals the number of nights (departure date minus arrival date) multiplied by the nightly price.
- The room is set if and only if the status is Checked In or Checked Out.
- The assigned room must belong to the reserved room type.
- For every night, the number of reservations of a room type with status Reserved or Checked In must not exceed the number of active rooms of that room type.
- A room is assigned to at most one reservation with status Checked In.

### INVOICE

The document produced at check-out that lists the nights, the nightly price, and the total price of a reservation.

| Attribute        | Description                                     | Data Type | Length/Precision | Validation Rules                           |
|------------------|-------------------------------------------------|-----------|------------------|--------------------------------------------|
| id               | Unique identifier                               | Long      | 19               | Primary Key, Sequence                      |
| invoice_number   | Number the system assigns to the invoice        | String    | 20               | Not Null, Unique                           |
| reservation_id   | Reservation the invoice bills                   | Long      | 19               | Not Null, Unique, Foreign Key (RESERVATION.id) |
| issued_at        | Date and time the invoice was produced          | DateTime  | -                | Not Null                                   |
| number_of_nights | Number of nights billed                         | Integer   | 10               | Not Null                                   |
| nightly_price    | Nightly price in CHF billed                     | Decimal   | 10,2             | Not Null, Min: 0, Max: 99999999.99         |
| total_price      | Total price in CHF the guest pays               | Decimal   | 10,2             | Not Null, Min: 0, Max: 99999999.99         |

#### Constraints

- The number of nights, the nightly price, and the total price equal those of the reservation.
- The total price equals the number of nights multiplied by the nightly price.
- An invoice exists only for a reservation with status Checked Out.

### STAFF_ACCOUNT

The username, password, and role with which a staff member signs in.

| Attribute     | Description                                         | Data Type | Length/Precision | Validation Rules                                    |
|---------------|-----------------------------------------------------|-----------|------------------|-----------------------------------------------------|
| id            | Unique identifier                                   | Long      | 19               | Primary Key, Sequence                               |
| username      | Name the staff member signs in with                 | String    | 50               | Not Null, Unique                                    |
| password_hash | Salted bcrypt or Argon2 hash of the password        | String    | 100              | Not Null                                            |
| role          | Role that grants the staff functions                | String    | 20               | Not Null, Values: Receptionist, Housekeeper, Manager |
| active        | Whether the account may sign in; false when deactivated | Boolean | 1              | Not Null                                            |
