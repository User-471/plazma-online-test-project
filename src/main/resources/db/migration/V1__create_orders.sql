CREATE TABLE orders (
    number text PRIMARY KEY,
    payment_status text NOT NULL CHECK (payment_status IN ('unpaid', 'paid')),
    currency text NOT NULL CHECK (currency = 'RUB'),
    payer_name text NOT NULL,
    payer_inn text NOT NULL,
    payer_kpp text NOT NULL,
    payer_address text NOT NULL,
    payer_email text NOT NULL,
    payer_is_fictional boolean NOT NULL,
    payer_note text NOT NULL,
    invoice_number text NOT NULL UNIQUE,
    invoice_filename text NOT NULL,
    invoice_is_training boolean NOT NULL,
    invoice_note text NOT NULL
);

CREATE TABLE order_items (
    order_number text NOT NULL REFERENCES orders (number),
    item_id integer NOT NULL CHECK (item_id > 0),
    client_name text NOT NULL,
    quantity integer NOT NULL CHECK (quantity > 0),
    unit text NOT NULL,
    status text NOT NULL,
    supplier_name text,
    supplier_sku text,
    unit_price_kopecks bigint CHECK (unit_price_kopecks >= 0),
    shipping_eta text,
    PRIMARY KEY (order_number, item_id),
    CONSTRAINT item_offer_matches_status CHECK (
        (status = 'pending' AND supplier_name IS NULL AND supplier_sku IS NULL
            AND unit_price_kopecks IS NULL AND shipping_eta IS NULL)
        OR
        (status = 'matched' AND supplier_name IS NOT NULL AND supplier_sku IS NOT NULL
            AND unit_price_kopecks IS NOT NULL)
    )
);
