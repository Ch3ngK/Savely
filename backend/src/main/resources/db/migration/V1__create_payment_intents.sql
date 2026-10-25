CREATE TABLE payment_intents (
    id UUID PRIMARY KEY,
    amount NUMERIC(14, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(32) NOT NULL, 
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT ck_payment_intents_amount 
        CHECK (amount BETWEEN  0.01 AND 999999999999.99),
    CONSTRAINT ck_payment_intents_currency 
        CHECK (currency = 'SGD'),
    CONSTRAINT ck_payment_intents_status 
        CHECK (status = 'CREATED')
);