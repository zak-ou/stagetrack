CREATE TABLE stagetrack.ai_analyses (
 id uuid PRIMARY KEY, user_id uuid NOT NULL REFERENCES stagetrack.users(id),
 job_offer_id uuid, document_version_id uuid,
 type varchar(20) NOT NULL CHECK(type IN ('JOB_ANALYSIS','CV_ANALYSIS','CV_MATCHING')),
 result text NOT NULL, provider varchar(32) NOT NULL, model varchar(160) NOT NULL,
 prompt_version varchar(32) NOT NULL, created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(user_id,job_offer_id) REFERENCES stagetrack.job_offers(user_id,id),
 FOREIGN KEY(user_id,document_version_id) REFERENCES stagetrack.document_versions(user_id,id)
);
CREATE INDEX analyses_owner ON stagetrack.ai_analyses(user_id,created_at);
CREATE TABLE stagetrack.ai_generations (
 id uuid PRIMARY KEY, user_id uuid NOT NULL REFERENCES stagetrack.users(id), application_id uuid,
 type varchar(32) NOT NULL CHECK(type IN ('COVER_LETTER','FOLLOW_UP','APPLICATION_EMAIL','LINKEDIN_MESSAGE','THANK_YOU_MESSAGE','SPONTANEOUS','INQUIRY')),
 content text NOT NULL, language varchar(2) NOT NULL CHECK(language IN ('FR','EN')),
 created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(user_id,application_id) REFERENCES stagetrack.applications(user_id,id)
);
CREATE INDEX generations_owner ON stagetrack.ai_generations(user_id,updated_at);
CREATE TABLE stagetrack.ai_conversations (
 id uuid PRIMARY KEY, user_id uuid NOT NULL REFERENCES stagetrack.users(id), title varchar(150) NOT NULL,
 interview boolean NOT NULL, job_offer_id uuid, application_id uuid, difficulty varchar(24), category varchar(24),
 created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(user_id,job_offer_id) REFERENCES stagetrack.job_offers(user_id,id),
 FOREIGN KEY(user_id,application_id) REFERENCES stagetrack.applications(user_id,id)
);
CREATE INDEX conversations_owner ON stagetrack.ai_conversations(user_id,interview,updated_at);
CREATE TABLE stagetrack.ai_messages (
 id uuid PRIMARY KEY, conversation_id uuid NOT NULL REFERENCES stagetrack.ai_conversations(id) ON DELETE CASCADE,
 role varchar(12) NOT NULL CHECK(role IN ('USER','ASSISTANT')), content text NOT NULL,
 created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
 position_number integer NOT NULL, UNIQUE(conversation_id,position_number)
);
CREATE TABLE stagetrack.ai_usage (
 id uuid PRIMARY KEY, user_id uuid NOT NULL REFERENCES stagetrack.users(id), feature varchar(40) NOT NULL,
 provider varchar(32) NOT NULL, model varchar(160) NOT NULL, input_tokens integer, output_tokens integer,
 status varchar(12) NOT NULL CHECK(status IN ('PENDING','SUCCESS','FAILED')),
 created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX usage_owner ON stagetrack.ai_usage(user_id,created_at);
