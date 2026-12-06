-- Setup → User Logs: every sign-in attempt – successful or refused – newest first.
-- A log outlives its account: when an account is deleted (Setup → Users → Delete user is a hard delete)
-- user_id becomes NULL and the username / display name snapshots keep the entry readable.

CREATE TABLE sign_in_logs (
    id            BIGINT GENERATED ALWAYS AS IDENTITY,
    user_id       BIGINT,                                -- NULL: unknown username, or account deleted since
    username      VARCHAR(150) NOT NULL,                 -- the account's username, or what was typed
    display_name  VARCHAR(100),                          -- the account's name at that time
    outcome       VARCHAR(20)  NOT NULL,
    ip_address    VARCHAR(45),                           -- IPv4 or IPv6
    user_agent    VARCHAR(255),                          -- browser / device, shortened
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),   -- when the attempt happened
    created_by    BIGINT,
    updated_at    TIMESTAMPTZ,
    updated_by    BIGINT,
    version       BIGINT       NOT NULL DEFAULT 0,
    is_deleted    BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_sign_in_logs PRIMARY KEY (id),
    CONSTRAINT fk_sign_in_logs_users FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_sign_in_logs_outcome
        CHECK (outcome IN ('SUCCESS', 'WRONG_PASSWORD', 'LOCKED', 'INACTIVE', 'UNKNOWN_ACCOUNT'))
);

CREATE INDEX idx_sign_in_logs_created_at ON sign_in_logs (created_at DESC);
CREATE INDEX idx_sign_in_logs_user_id ON sign_in_logs (user_id);

COMMENT ON TABLE sign_in_logs IS 'Every sign-in attempt (Setup → User Logs). Append-only.';
