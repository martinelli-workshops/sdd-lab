-- Test data of UC-002 Reserve Room Online.
-- The tests fix "today" at 2027-06-01 (Europe/Zurich) and reserve stays in 2028, which the UC-001 tests never
-- search. They reserve the room types of R__uc001_search_available_room_types.sql: Twin (1 active room,
-- 180.00) and Double (1 active room, 180.00). Fixed ids above the sequences' range.

-- A returning guest (BR-002): reserving with this email in other capitalization replaces the names
MERGE INTO guest (id, first_name, last_name, email) KEY (id) VALUES
    (2001, 'Clara', 'Brunner', 'clara.brunner@example.com');
