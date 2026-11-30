CREATE SEQUENCE guest_seq START WITH 1 INCREMENT BY 1 CACHE 50;

CREATE TABLE guest
(
    id         BIGINT DEFAULT nextval('guest_seq') PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name  VARCHAR(100) NOT NULL,
    email      VARCHAR(255),
    CONSTRAINT guest_email_uk UNIQUE (email),
    CONSTRAINT guest_email_ck CHECK (email IS NULL OR REGEXP_LIKE(email, '^[^@\s]+@[^@\s]+\.[^@\s]+$'))
);
