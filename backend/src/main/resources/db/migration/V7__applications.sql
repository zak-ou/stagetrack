CREATE TABLE stagetrack.applications (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL,
    company_id uuid NOT NULL,
    job_offer_id uuid,
    contact_id uuid,
    title varchar(180) NOT NULL CHECK (trim(title) <> ''),
    status varchar(24) NOT NULL CHECK (status IN
        ('DRAFT','APPLIED','IN_REVIEW','INTERVIEW','OFFER_RECEIVED','ACCEPTED','REJECTED','WITHDRAWN')),
    application_channel varchar(24) NOT NULL CHECK (application_channel IN
        ('EMAIL','LINKEDIN','COMPANY_WEBSITE','REFERRAL','OTHER')),
    priority varchar(12) NOT NULL CHECK (priority IN ('LOW','MEDIUM','HIGH')),
    applied_at date,
    notes varchar(10000),
    created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    archived_at timestamp with time zone,
    FOREIGN KEY (user_id, company_id) REFERENCES stagetrack.companies(user_id, id),
    FOREIGN KEY (user_id, company_id, job_offer_id) REFERENCES stagetrack.job_offers(user_id, company_id, id),
    FOREIGN KEY (user_id, company_id, contact_id) REFERENCES stagetrack.contacts(user_id, company_id, id)
);
CREATE INDEX applications_filters ON stagetrack.applications(user_id, archived_at, status, priority);
CREATE INDEX applications_company ON stagetrack.applications(user_id, company_id, job_offer_id);
CREATE INDEX applications_contact ON stagetrack.applications(contact_id);
