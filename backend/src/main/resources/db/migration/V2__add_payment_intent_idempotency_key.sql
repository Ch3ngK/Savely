ALTER TABLE payment_intents
    ADD COLUMN idempotency_key VARCHAR(128),
    ADD CONSTRAINT uq_payment_intents_idempotency_key
        UNIQUE (idempotency_key);
