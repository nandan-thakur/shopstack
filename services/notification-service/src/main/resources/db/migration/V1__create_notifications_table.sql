CREATE TABLE notifications (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    order_id   BIGINT       NOT NULL,
    channel    VARCHAR(40)  NOT NULL DEFAULT 'EMAIL',
    message    VARCHAR(500) NOT NULL,
    sent_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_notifications_user_id ON notifications (user_id);
CREATE UNIQUE INDEX ux_notifications_order_channel ON notifications (order_id, channel);
