CREATE TABLE stagetrack.contacts (
    id uuid PRIMARY KEY,
    user_id uuid NOT NULL,
    company_id uuid NOT NULL,
    first_name varchar(80) NOT NULL,
    last_name varchar(80) NOT NULL,
    position varchar(120),
    email varchar(254),
    phone varchar(40),
    linked_in_url varchar(2048),
    notes varchar(10000),
    created_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp with time zone NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, company_id, id),
    FOREIGN KEY (user_id, company_id) REFERENCES stagetrack.companies(user_id, id)
);
