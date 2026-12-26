CREATE TABLE stagetrack.documents (
 id uuid PRIMARY KEY, user_id uuid NOT NULL REFERENCES stagetrack.users(id),
 name varchar(160) NOT NULL CHECK(trim(name)<>''),
 description varchar(2000), type varchar(20) NOT NULL CHECK(type IN ('CV','COVER_LETTER','CERTIFICATE','DIPLOMA','PORTFOLIO','OTHER')),
 created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
 archived_at timestamp with time zone,
 UNIQUE(user_id,id)
);
CREATE INDEX documents_library ON stagetrack.documents(user_id,archived_at,type,updated_at);

CREATE TABLE stagetrack.document_versions (
 id uuid PRIMARY KEY, user_id uuid NOT NULL, document_id uuid NOT NULL,
 version_number integer NOT NULL CHECK(version_number>0),
 original_file_name varchar(255) NOT NULL, storage_key uuid NOT NULL UNIQUE,
 mime_type varchar(120) NOT NULL, size_bytes bigint NOT NULL CHECK(size_bytes>0),
 checksum char(64) NOT NULL, notes varchar(2000),
 created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(document_id,version_number), UNIQUE(user_id,id),
 FOREIGN KEY(user_id,document_id) REFERENCES stagetrack.documents(user_id,id)
);

CREATE TABLE stagetrack.application_documents (
 id uuid PRIMARY KEY, user_id uuid NOT NULL, application_id uuid NOT NULL, document_version_id uuid NOT NULL,
 attached_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
 detached_at timestamp with time zone,
 FOREIGN KEY(user_id,application_id) REFERENCES stagetrack.applications(user_id,id),
 FOREIGN KEY(user_id,document_version_id) REFERENCES stagetrack.document_versions(user_id,id)
);
CREATE INDEX attachments_application ON stagetrack.application_documents(application_id,detached_at);
CREATE INDEX attachments_version ON stagetrack.application_documents(document_version_id,detached_at);
