CREATE TABLE orders (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id      BIGINT        NOT NULL,
    product_name VARCHAR(200)  NOT NULL,
    quantity     INT           NOT NULL,
    unit_price   NUMERIC(12,2) NOT NULL,
    total_amount NUMERIC(14,2) NOT NULL,
    status       VARCHAR(20)   NOT NULL DEFAULT 'CREATED',
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now()
);
