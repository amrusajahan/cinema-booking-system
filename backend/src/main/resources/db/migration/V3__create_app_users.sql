CREATE TABLE app_users (
                           id            BIGSERIAL PRIMARY KEY,
                           username      VARCHAR(50)  NOT NULL,
                           password_hash VARCHAR(100) NOT NULL,
                           role          VARCHAR(20)  NOT NULL,
                           enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
                           created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Case-insensitive uniqueness: "Admin" and "admin" are the same person.
CREATE UNIQUE INDEX uq_app_users_username ON app_users (lower(username));