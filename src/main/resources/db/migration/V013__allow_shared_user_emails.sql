-- One person may hold several user accounts (e.g. a personal and an admin account): accounts may share
-- an email address (invitations, password links and later OTPs go to it, naming the username).
-- Sign-in and "Forgot password" use the USERNAME only, which stays unique (uk_users_username).

DROP INDEX uk_users_email;
CREATE INDEX idx_users_email ON users (LOWER(email));

COMMENT ON COLUMN users.email IS 'Where invitations, password links and OTPs are sent. May be shared by several accounts.';
COMMENT ON COLUMN users.username IS 'Sign-in name – unique (case-insensitive). May look like an email but is separate from it.';
