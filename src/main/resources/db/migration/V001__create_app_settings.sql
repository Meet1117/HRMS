-- Baseline migration: proves Flyway runs and sets the pattern every table follows
-- (mandatory audit columns, soft delete, optimistic-lock version, named constraints).

CREATE TABLE app_settings (
    id            BIGINT GENERATED ALWAYS AS IDENTITY,
    setting_key   VARCHAR(100) NOT NULL,
    setting_value TEXT,
    description   VARCHAR(255),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by    BIGINT,
    updated_at    TIMESTAMPTZ,
    updated_by    BIGINT,
    version       BIGINT       NOT NULL DEFAULT 0,
    is_deleted    BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_app_settings PRIMARY KEY (id),
    CONSTRAINT uk_app_settings_setting_key UNIQUE (setting_key)
);

COMMENT ON TABLE app_settings IS 'System-level key/value settings';
