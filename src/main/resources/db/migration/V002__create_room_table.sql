CREATE SEQUENCE room_seq START WITH 1 INCREMENT BY 1 CACHE 50;

CREATE TABLE room
(
    id           BIGINT DEFAULT nextval('room_seq') PRIMARY KEY,
    room_number  VARCHAR(10) NOT NULL,
    room_type_id BIGINT      NOT NULL,
    room_status  VARCHAR(20) NOT NULL,
    active       BOOLEAN     NOT NULL,
    CONSTRAINT room_room_number_uk UNIQUE (room_number),
    CONSTRAINT room_room_type_id_fk FOREIGN KEY (room_type_id) REFERENCES room_type (id),
    CONSTRAINT room_room_status_ck CHECK (room_status IN ('CLEAN', 'DIRTY', 'OUT_OF_SERVICE')),
    -- target of reservation_room_fk: a reservation's room belongs to its room type
    CONSTRAINT room_id_room_type_id_uk UNIQUE (id, room_type_id)
);
