-- Setup → Users: an account is created and edited with first name, last name and contact number.
-- display_name stays (it is what every screen shows) and is now kept as "first last" by the code.

ALTER TABLE users ADD COLUMN first_name VARCHAR(50);
ALTER TABLE users ADD COLUMN last_name  VARCHAR(50);
ALTER TABLE users ADD COLUMN phone      VARCHAR(20);

-- Existing accounts: first word of the display name → first name, the rest → last name
UPDATE users SET
    first_name = LEFT(SPLIT_PART(TRIM(display_name), ' ', 1), 50),
    last_name  = CASE WHEN POSITION(' ' IN TRIM(display_name)) > 0
                      THEN NULLIF(LEFT(TRIM(SUBSTRING(TRIM(display_name) FROM POSITION(' ' IN TRIM(display_name)) + 1)), 50), '')
                 END;

ALTER TABLE users ALTER COLUMN first_name SET NOT NULL;

COMMENT ON COLUMN users.phone IS 'Contact number as entered (digits, spaces, -, leading +).';
