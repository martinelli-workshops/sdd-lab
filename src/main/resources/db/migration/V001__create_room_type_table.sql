CREATE SEQUENCE room_type_seq START WITH 1 INCREMENT BY 1 CACHE 50;

CREATE TABLE room_type
(
    id            BIGINT DEFAULT nextval('room_type_seq') PRIMARY KEY,
    name          VARCHAR(50)    NOT NULL,
    capacity      INTEGER        NOT NULL,
    nightly_price DECIMAL(10, 2) NOT NULL,
    active        BOOLEAN        NOT NULL,
    CONSTRAINT room_type_name_uk UNIQUE (name),
    CONSTRAINT room_type_capacity_ck CHECK (capacity BETWEEN 1 AND 10),
    CONSTRAINT room_type_nightly_price_ck CHECK (nightly_price BETWEEN 0 AND 99999999.99)
);
