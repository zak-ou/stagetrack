CREATE TABLE stagetrack.application_status_history (
    id uuid PRIMARY KEY,
    application_id uuid NOT NULL REFERENCES stagetrack.applications(id),
    previous_status varchar(24),
    new_status varchar(24) NOT NULL,
    changed_at timestamp with time zone NOT NULL,
    notes varchar(2000),
    correction boolean NOT NULL DEFAULT false,
    sequence_number bigint GENERATED ALWAYS AS IDENTITY,
    CHECK (previous_status IS NULL OR previous_status <> new_status)
);
CREATE INDEX history_order ON stagetrack.application_status_history(application_id, sequence_number);
