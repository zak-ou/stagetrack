ALTER TABLE stagetrack.refresh_tokens ADD COLUMN extension_session_id uuid;
CREATE INDEX extension_sessions ON stagetrack.refresh_tokens(user_id,extension_session_id,revoked_at);
CREATE TABLE stagetrack.extension_codes (
 code_hash varchar(64) PRIMARY KEY,
 web_session uuid NOT NULL REFERENCES stagetrack.refresh_tokens(id) ON DELETE CASCADE,
 challenge varchar(43) NOT NULL,
 state_hash varchar(64) NOT NULL,
 expires_at timestamp with time zone NOT NULL
);
CREATE INDEX extension_codes_expiry ON stagetrack.extension_codes(expires_at);
