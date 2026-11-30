ALTER TABLE reservations ALTER COLUMN customer_id DROP NOT NULL;
ALTER TABLE reservations ADD COLUMN customer_name VARCHAR(120);
ALTER TABLE reservations ADD COLUMN customer_phone VARCHAR(40);
ALTER TABLE reservations ADD CONSTRAINT reservation_contact_required CHECK (
    customer_id IS NOT NULL OR (
        customer_name IS NOT NULL AND btrim(customer_name) <> '' AND
        customer_phone IS NOT NULL AND btrim(customer_phone) <> ''
    )
);
