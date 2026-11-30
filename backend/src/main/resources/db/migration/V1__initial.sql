CREATE EXTENSION IF NOT EXISTS btree_gist;
CREATE TABLE users (id BIGSERIAL PRIMARY KEY, name VARCHAR(120) NOT NULL, email VARCHAR(255) NOT NULL UNIQUE, phone VARCHAR(40) NOT NULL, password_hash VARCHAR(255) NOT NULL, role VARCHAR(20) NOT NULL CHECK (role IN ('CUSTOMER','ADMIN')), created_at TIMESTAMPTZ NOT NULL DEFAULT now());
CREATE TABLE pitches (id BIGSERIAL PRIMARY KEY, name VARCHAR(120) NOT NULL, description TEXT, active BOOLEAN NOT NULL DEFAULT TRUE);
CREATE TABLE opening_periods (id BIGSERIAL PRIMARY KEY, pitch_id BIGINT NOT NULL REFERENCES pitches(id) ON DELETE CASCADE, weekday SMALLINT NOT NULL CHECK (weekday BETWEEN 1 AND 7), start_time TIME NOT NULL, end_time TIME NOT NULL, CHECK (start_time < end_time));
CREATE TABLE booking_rules (id BIGINT PRIMARY KEY CHECK (id=1), increment_minutes INTEGER NOT NULL DEFAULT 30 CHECK (increment_minutes>0), min_minutes INTEGER NOT NULL DEFAULT 60 CHECK (min_minutes>0), max_minutes INTEGER NOT NULL DEFAULT 180 CHECK (max_minutes>=min_minutes));
INSERT INTO booking_rules(id,increment_minutes,min_minutes,max_minutes) VALUES (1,30,60,180);
CREATE TABLE reservations (id BIGSERIAL PRIMARY KEY, customer_id BIGINT NOT NULL REFERENCES users(id), pitch_id BIGINT NOT NULL REFERENCES pitches(id), start_at TIMESTAMPTZ NOT NULL, end_at TIMESTAMPTZ NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED' CHECK (status IN ('CONFIRMED','CANCELLED')), created_at TIMESTAMPTZ NOT NULL DEFAULT now(), CHECK (start_at < end_at));
ALTER TABLE reservations ADD CONSTRAINT no_pitch_reservation_overlap EXCLUDE USING gist (pitch_id WITH =, tstzrange(start_at,end_at,'[)') WITH &&) WHERE (status='CONFIRMED');
CREATE INDEX reservations_customer_start_idx ON reservations(customer_id,start_at);
