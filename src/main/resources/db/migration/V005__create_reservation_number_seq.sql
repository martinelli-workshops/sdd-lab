-- UC-002 BR-003: A reservation number is unique and never reused, also not after a cancellation.
CREATE SEQUENCE reservation_number_seq START WITH 1 INCREMENT BY 1 NO CYCLE;
