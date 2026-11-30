CREATE SEQUENCE reservation_seq START WITH 1 INCREMENT BY 1 CACHE 50;

CREATE TABLE reservation
(
    id                 BIGINT DEFAULT nextval('reservation_seq') PRIMARY KEY,
    reservation_number VARCHAR(10)    NOT NULL,
    guest_id           BIGINT         NOT NULL,
    room_type_id       BIGINT         NOT NULL,
    room_id            BIGINT,
    arrival_date       DATE           NOT NULL,
    departure_date     DATE           NOT NULL,
    number_of_persons  INTEGER        NOT NULL,
    nightly_price      DECIMAL(10, 2) NOT NULL,
    total_price        DECIMAL(10, 2) NOT NULL,
    status             VARCHAR(20)    NOT NULL,
    created_at         TIMESTAMP      NOT NULL,
    CONSTRAINT reservation_reservation_number_uk UNIQUE (reservation_number),
    CONSTRAINT reservation_guest_id_fk FOREIGN KEY (guest_id) REFERENCES guest (id),
    CONSTRAINT reservation_room_type_id_fk FOREIGN KEY (room_type_id) REFERENCES room_type (id),
    CONSTRAINT reservation_room_id_fk FOREIGN KEY (room_id, room_type_id) REFERENCES room (id, room_type_id),
    CONSTRAINT reservation_departure_date_ck CHECK (departure_date > arrival_date),
    CONSTRAINT reservation_number_of_persons_ck CHECK (number_of_persons BETWEEN 1 AND 10),
    CONSTRAINT reservation_nightly_price_ck CHECK (nightly_price BETWEEN 0 AND 99999999.99),
    CONSTRAINT reservation_total_price_ck CHECK (total_price BETWEEN 0 AND 99999999.99
        AND total_price = DATEDIFF(DAY, arrival_date, departure_date) * nightly_price),
    CONSTRAINT reservation_status_ck CHECK (status IN ('RESERVED', 'CHECKED_IN', 'CHECKED_OUT', 'CANCELLED', 'NO_SHOW')),
    CONSTRAINT reservation_room_id_ck CHECK ((room_id IS NOT NULL) = (status IN ('CHECKED_IN', 'CHECKED_OUT')))
);
