ALTER TABLE payments
    ADD COLUMN provider_order_id VARCHAR(128) NULL AFTER provider,
    ADD CONSTRAINT uq_payments_provider_order UNIQUE (provider, provider_order_id);
