CREATE INDEX applications_owner_created ON stagetrack.applications(user_id, archived_at, created_at);
CREATE INDEX companies_owner_created ON stagetrack.companies(user_id, created_at);
CREATE INDEX offers_owner_created ON stagetrack.job_offers(user_id, created_at);
CREATE INDEX status_history_activity ON stagetrack.application_status_history(changed_at, application_id);
