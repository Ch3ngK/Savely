CREATE TABLE user_credentials(
    user_id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL
        CONSTRAINT ck_user_credentials_email CHECK(trim(email) != '' AND trim(email) = email AND trim(email) = email),
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL, 
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT
);

CREATE UNIQUE INDEX uq_user_credentials_email_lower ON 
user_credentials(lower(email));