CREATE TABLE role
(
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE app_user
(
    id SERIAL PRIMARY KEY,
    role_id INT NOT NULL REFERENCES role(id),
    first_name VARCHAR(50) NOT NULL,
    last_name VARCHAR(50) NOT NULL,
    middle_name VARCHAR(50) NOT NULL
);

CREATE TABLE zone
(
    id SERIAL PRIMARY KEY,
    name VARCHAR NOT NULL,
    type VARCHAR NOT NULL
);

CREATE TABLE role_zone
(
    role_id INTEGER REFERENCES role(id),
    zone_id INTEGER REFERENCES zone(id),
    PRIMARY KEY (role_id, zone_id)
);

CREATE TABLE request
(
    id SERIAL PRIMARY KEY,
    status VARCHAR NOT NULL,
    recipient_id INTEGER NOT NULL REFERENCES app_user(id),
    requester_id INTEGER NOT NULL REFERENCES app_user(id)
);

CREATE TABLE request_zone
(
    zone_id INTEGER REFERENCES zone(id),
    request_id INTEGER REFERENCES request(id) ON DELETE CASCADE,
    PRIMARY KEY (zone_id, request_id)
);

CREATE TABLE access
(
    id SERIAL PRIMARY KEY,
    zone_id INTEGER NOT NULL REFERENCES zone(id),
    request_id INTEGER NOT NULL REFERENCES request(id),
    expires_at DATE
);

CREATE TABLE access_history
(
    id SERIAL PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES app_user(id),
    zone_id INTEGER NOT NULL REFERENCES zone(id),
    granted_at DATE NOT NULL,
    expires_at DATE,
    revoked_at DATE
);