CREATE TABLE email_registration_codes (
    email VARCHAR(255) PRIMARY KEY,
    code_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    sent_at TIMESTAMPTZ NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE email_delivery_budget (
    day DATE PRIMARY KEY,
    sent INTEGER NOT NULL DEFAULT 0
);
