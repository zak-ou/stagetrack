ALTER TABLE stagetrack.users ADD COLUMN email_reminders boolean NOT NULL DEFAULT false;
CREATE TABLE stagetrack.notifications (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES stagetrack.users(id),
    reminder_id uuid UNIQUE,
    type varchar(24) NOT NULL CHECK (type IN ('INTERVIEW_REMINDER','FOLLOW_UP_REMINDER','DEADLINE_REMINDER','SYSTEM')),
    title varchar(200) NOT NULL,
    message varchar(1000) NOT NULL,
    related_resource_id uuid,
    related_resource_type varchar(32),
    read_at timestamp with time zone,
    created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id,reminder_id) REFERENCES stagetrack.reminders(user_id,id)
);
CREATE INDEX notifications_recent ON stagetrack.notifications(user_id,created_at);
CREATE INDEX notifications_unread ON stagetrack.notifications(user_id,read_at,created_at);
