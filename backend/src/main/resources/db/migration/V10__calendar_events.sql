ALTER TABLE stagetrack.applications ADD CONSTRAINT applications_owner_key UNIQUE(user_id,id);
ALTER TABLE stagetrack.job_offers ADD CONSTRAINT offers_owner_key UNIQUE(user_id,id);

CREATE TABLE stagetrack.calendar_events (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES stagetrack.users(id),
    application_id uuid,
    job_offer_id uuid,
    title varchar(180) NOT NULL CHECK (trim(title) <> ''),
    description varchar(5000),
    type varchar(24) NOT NULL CHECK (type IN ('INTERVIEW','FOLLOW_UP','APPLICATION_DEADLINE','PERSONAL')),
    start_at timestamp with time zone NOT NULL,
    end_at timestamp with time zone NOT NULL,
    all_day boolean NOT NULL DEFAULT false,
    location varchar(300),
    meeting_url varchar(2048),
    interview_type varchar(16) CHECK (interview_type IN ('TECHNICAL','HR','OTHER')),
    mode varchar(16) CHECK (mode IN ('ONSITE','PHONE','VIDEO')),
    status varchar(16) NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('SCHEDULED','COMPLETED','CANCELLED')),
    created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at timestamp with time zone,
    CHECK (end_at > start_at),
    UNIQUE(user_id,id),
    FOREIGN KEY (user_id,application_id) REFERENCES stagetrack.applications(user_id,id),
    FOREIGN KEY (user_id,job_offer_id) REFERENCES stagetrack.job_offers(user_id,id)
);
CREATE INDEX events_period ON stagetrack.calendar_events(user_id,start_at,end_at);
CREATE INDEX events_actions ON stagetrack.calendar_events(user_id,status,type,start_at);
CREATE INDEX events_application ON stagetrack.calendar_events(user_id,application_id);
CREATE INDEX offers_deadline ON stagetrack.job_offers(user_id,deadline);
