CREATE TABLE users (
    id UUID PRIMARY KEY,
    display_name VARCHAR(100) NOT NULL
        CONSTRAINT ck_users_display_name CHECK (trim(display_name) != ''),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL 
);