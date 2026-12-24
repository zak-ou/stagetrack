CREATE TABLE stagetrack.job_offers (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL,
    company_id uuid NOT NULL,
    title varchar(180) NOT NULL CHECK (trim(title) <> ''),
    description varchar(10000),
    source varchar(24) NOT NULL CHECK (source IN ('LINKEDIN','INDEED','COMPANY_WEBSITE','OTHER')),
    source_url varchar(2048),
    employment_type varchar(24) NOT NULL CHECK (employment_type IN
        ('INTERNSHIP','FULL_TIME','PART_TIME','FREELANCE','APPRENTICESHIP','OTHER')),
    work_mode varchar(16) NOT NULL CHECK (work_mode IN ('ONSITE','REMOTE','HYBRID','UNSPECIFIED')),
    location varchar(180),
    required_skills varchar(2000),
    published_at date,
    deadline date,
    created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    archived_at timestamp with time zone,
    CHECK (deadline >= published_at),
    UNIQUE (user_id, company_id, id),
    FOREIGN KEY (user_id, company_id) REFERENCES stagetrack.companies(user_id, id)
);
CREATE INDEX offers_filters ON stagetrack.job_offers(user_id, archived_at, employment_type, work_mode);
