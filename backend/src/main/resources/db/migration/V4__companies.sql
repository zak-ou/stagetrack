CREATE TABLE stagetrack.companies (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL REFERENCES stagetrack.users(id),
    name varchar(180) NOT NULL CHECK (trim(name) <> ''),
    industry varchar(120),
    website varchar(2048),
    location varchar(180),
    description varchar(10000),
    logo_url varchar(2048),
    created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    archived_at timestamp with time zone,
    UNIQUE (user_id, id)
);
CREATE INDEX companies_owner_name ON stagetrack.companies(user_id, archived_at, name);
