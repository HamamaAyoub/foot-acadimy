ALTER TABLE reservations
    ADD COLUMN created_by BIGINT REFERENCES users(id),
    ADD COLUMN modified_by BIGINT REFERENCES users(id),
    ADD COLUMN modified_at TIMESTAMPTZ;
