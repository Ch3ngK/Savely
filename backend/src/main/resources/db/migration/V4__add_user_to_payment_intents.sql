ALTER TABLE payment_intents 
    ADD COLUMN user_id UUID,
    ADD CONSTRAINT userConstraint 
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT;