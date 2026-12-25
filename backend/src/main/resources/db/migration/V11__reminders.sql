CREATE TABLE stagetrack.reminders (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL,
    event_id uuid NOT NULL,
    remind_at timestamp with time zone NOT NULL,
    channel varchar(12) NOT NULL CHECK (channel IN ('IN_APP','EMAIL')),
    status varchar(12) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','PROCESSING','SENT','FAILED','CANCELLED')),
    sent_at timestamp with time zone,
    retry_count integer NOT NULL DEFAULT 0 CHECK (retry_count >= 0),
    next_attempt_at timestamp with time zone,
    lease_id uuid,
    lease_until timestamp with time zone,
    created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(user_id,id),
    FOREIGN KEY (user_id,event_id) REFERENCES stagetrack.calendar_events(user_id,id)
);
CREATE INDEX reminders_due ON stagetrack.reminders(status,remind_at);
CREATE INDEX reminders_lease ON stagetrack.reminders(status,lease_until);
CREATE INDEX reminders_event ON stagetrack.reminders(user_id,event_id,remind_at);
CREATE INDEX reminders_owner ON stagetrack.reminders(user_id,remind_at);
