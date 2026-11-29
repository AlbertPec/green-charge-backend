-- Required for the exclusion constraint (equality on charger_id + range overlap)
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE users (
                       id         UUID      PRIMARY KEY,
                       created_at TIMESTAMP NOT NULL DEFAULT (now() AT TIME ZONE 'UTC')
);

CREATE TABLE charger (
                         id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                         name      VARCHAR(100) NOT NULL UNIQUE,
                         location  VARCHAR(200) NOT NULL,
                         power_kw  INTEGER      NOT NULL CHECK (power_kw > 0)
);

CREATE TABLE reservation (
                             id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                             charger_id   BIGINT      NOT NULL REFERENCES charger (id),
                             user_id      UUID        NOT NULL REFERENCES users (id),
                             start_time   TIMESTAMP   NOT NULL,
                             end_time     TIMESTAMP   NOT NULL,
                             status       VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
                             created_at   TIMESTAMP   NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
                             cancelled_at TIMESTAMP,

                             CONSTRAINT reservation_status_valid
                                 CHECK (status IN ('ACTIVE', 'CANCELLED')),

    -- Duration must be a whole number of hours between 1 and 6
                             CONSTRAINT reservation_duration_valid
                                 CHECK (end_time - start_time IN (
                                     INTERVAL '1 hour', INTERVAL '2 hours', INTERVAL '3 hours',
                                     INTERVAL '4 hours', INTERVAL '5 hours', INTERVAL '6 hours')),

    -- No two ACTIVE reservations of the same charger may overlap.
    -- tsrange is half-open [start, end), so back-to-back reservations are allowed.
    -- Cancelled reservations are ignored, which frees the slot again.
                             CONSTRAINT reservation_no_overlap
                                 EXCLUDE USING gist (
            charger_id WITH =,
            tsrange(start_time, end_time) WITH &&
        ) WHERE (status = 'ACTIVE')
);

-- "My reservations" list
CREATE INDEX idx_reservation_user ON reservation (user_id, start_time);