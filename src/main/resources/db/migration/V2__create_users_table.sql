-- V2: Create application users table

CREATE TABLE app_users (
                           id UUID PRIMARY KEY,

                           name VARCHAR(100) NOT NULL,

                           email VARCHAR(254) NOT NULL,

                           password_hash VARCHAR(255) NOT NULL,

                           role VARCHAR(20) NOT NULL DEFAULT 'USER',

                           created_at TIMESTAMP WITH TIME ZONE NOT NULL
                                                     DEFAULT CURRENT_TIMESTAMP,

                           updated_at TIMESTAMP WITH TIME ZONE NOT NULL
                                                     DEFAULT CURRENT_TIMESTAMP,

                           CONSTRAINT chk_app_users_role
                               CHECK (role IN ('USER', 'ADMIN'))
);

-- Ensure email uniqueness regardless of letter casing
CREATE UNIQUE INDEX uk_app_users_email_lower
    ON app_users (LOWER(email));
