ALTER TABLE stagetrack.job_offers ADD COLUMN from_extension boolean NOT NULL DEFAULT false;
CREATE TABLE stagetrack.capture_receipts (
 user_id uuid NOT NULL, request_id uuid NOT NULL,
 fingerprint varchar(43) NOT NULL, offer_id uuid NOT NULL, application_id uuid,
 PRIMARY KEY(user_id,request_id),
 FOREIGN KEY(user_id,offer_id) REFERENCES stagetrack.job_offers(user_id,id),
 FOREIGN KEY(user_id,application_id) REFERENCES stagetrack.applications(user_id,id)
);
CREATE INDEX capture_offers ON stagetrack.job_offers(user_id,source);
CREATE INDEX capture_companies ON stagetrack.companies(user_id,name);
