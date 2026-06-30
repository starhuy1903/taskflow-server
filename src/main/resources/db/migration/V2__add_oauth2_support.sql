ALTER TABLE users
    ALTER COLUMN password_hash DROP NOT NULL;
ALTER TABLE users
    ADD COLUMN provider VARCHAR(20) NOT NULL DEFAULT 'LOCAL';
ALTER TABLE users
    ADD COLUMN provider_id VARCHAR(255);
ALTER TABLE users
    ADD CONSTRAINT uq_users_provider_provider_id UNIQUE (provider, provider_id);