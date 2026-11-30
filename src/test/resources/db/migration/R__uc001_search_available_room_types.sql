-- Test data of UC-001 Search Available Room Types.
-- The tests fix "today" at 2027-06-01 (Europe/Zurich). Fixed ids above the sequences' range.
-- Ids are not in name or price order, so the result order (BR-007) cannot come from insertion order.

MERGE INTO room_type (id, name, capacity, nightly_price, active) KEY (id) VALUES
    (1001, 'Twin',         2, 180.00, TRUE),
    (1002, 'Family',       4, 250.00, TRUE),
    (1003, 'Double',       2, 180.00, TRUE),
    (1004, 'Single',       1, 120.00, TRUE),
    -- active, but without an active room: never has a free room (BR-005)
    (1005, 'Junior Suite', 3, 220.00, TRUE),
    -- the largest capacity, but deactivated: never offered, not the largest capacity of A2 (BR-004)
    (1006, 'Suite',        6, 400.00, FALSE);

MERGE INTO room (id, room_number, room_type_id, room_status, active) KEY (id) VALUES
    (1001, '203', 1001, 'CLEAN',          TRUE),
    (1002, '401', 1002, 'CLEAN',          TRUE),
    (1003, '201', 1003, 'CLEAN',          TRUE),
    -- deactivated room: does not count as a room of Double (BR-005)
    (1004, '202', 1003, 'CLEAN',          FALSE),
    (1005, '101', 1004, 'CLEAN',          TRUE),
    -- Out of Service still counts as an active room of Single (BR-005)
    (1006, '102', 1004, 'OUT_OF_SERVICE', TRUE),
    (1007, '301', 1005, 'CLEAN',          FALSE),
    (1008, '601', 1006, 'CLEAN',          TRUE);

MERGE INTO guest (id, first_name, last_name, email) KEY (id) VALUES
    (1001, 'Anna',  'Meier',  'anna.meier@example.com'),
    (1002, 'Bruno', 'Keller', 'bruno.keller@example.com');

MERGE INTO reservation (id, reservation_number, guest_id, room_type_id, room_id, arrival_date, departure_date,
                        number_of_persons, nightly_price, total_price, status, created_at) KEY (id) VALUES
    -- Family, 1 room: booked for the nights 2027-08-10 and 2027-08-11
    (1001, 'T1001', 1001, 1002, NULL, DATE '2027-08-10', DATE '2027-08-12', 4, 250.00, 500.00, 'RESERVED', TIMESTAMP '2027-05-01 10:00:00'),
    -- Double, 1 active room: booked for the nights 2027-09-01 and 2027-09-02
    (1002, 'T1002', 1002, 1003, NULL, DATE '2027-09-01', DATE '2027-09-03', 2, 180.00, 360.00, 'RESERVED', TIMESTAMP '2027-05-01 10:00:00'),
    -- Twin, 1 room: same nights, but none of these statuses occupies a room
    (1003, 'T1003', 1001, 1001, NULL, DATE '2027-09-01', DATE '2027-09-03', 2, 180.00, 360.00, 'CANCELLED', TIMESTAMP '2027-05-01 10:00:00'),
    (1004, 'T1004', 1002, 1001, 1001, DATE '2027-09-01', DATE '2027-09-03', 2, 180.00, 360.00, 'CHECKED_OUT', TIMESTAMP '2027-05-01 10:00:00'),
    (1005, 'T1005', 1001, 1001, NULL, DATE '2027-09-01', DATE '2027-09-03', 2, 180.00, 360.00, 'NO_SHOW', TIMESTAMP '2027-05-01 10:00:00'),
    -- Single, 2 active rooms (one Out of Service): one reservation on the night 2027-10-01 leaves a room free
    (1006, 'T1006', 1001, 1004, NULL, DATE '2027-10-01', DATE '2027-10-02', 1, 120.00, 120.00, 'RESERVED', TIMESTAMP '2027-05-01 10:00:00'),
    -- Single: Reserved and Checked In on the night 2027-10-05 occupy both rooms
    (1007, 'T1007', 1001, 1004, NULL, DATE '2027-10-05', DATE '2027-10-06', 1, 120.00, 120.00, 'RESERVED', TIMESTAMP '2027-05-01 10:00:00'),
    (1008, 'T1008', 1002, 1004, 1005, DATE '2027-10-05', DATE '2027-10-06', 1, 120.00, 120.00, 'CHECKED_IN', TIMESTAMP '2027-05-01 10:00:00');
