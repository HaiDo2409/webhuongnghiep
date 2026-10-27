ALTER TABLE app_users DROP CONSTRAINT app_users_role_check;
ALTER TABLE app_users ADD CONSTRAINT app_users_role_check CHECK (role IN ('STUDENT','TEACHER','ADMIN'));
CREATE TABLE classrooms (
 id UUID PRIMARY KEY, name VARCHAR(100) NOT NULL, academic_year VARCHAR(30) NOT NULL,
 join_code VARCHAR(32) NOT NULL UNIQUE, active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(name,academic_year)
);
CREATE TABLE classroom_teachers (
 classroom_id UUID NOT NULL REFERENCES classrooms(id), user_id UUID NOT NULL REFERENCES app_users(id),
 PRIMARY KEY(classroom_id,user_id)
);
CREATE TABLE classroom_memberships (
 classroom_id UUID NOT NULL REFERENCES classrooms(id), user_id UUID NOT NULL REFERENCES app_users(id),
 status VARCHAR(20) NOT NULL CHECK(status IN ('PENDING','APPROVED','REJECTED')),
 requested_at TIMESTAMPTZ NOT NULL DEFAULT now(), reviewed_by UUID REFERENCES app_users(id), reviewed_at TIMESTAMPTZ,
 PRIMARY KEY(classroom_id,user_id)
);
CREATE INDEX memberships_student ON classroom_memberships(user_id,status);
CREATE TABLE approved_google_accounts (
 email VARCHAR(320) PRIMARY KEY CHECK(email=lower(btrim(email))),
 display_name VARCHAR(100) NOT NULL, user_id UUID UNIQUE REFERENCES app_users(id), enabled BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE parent_resources (
 id INTEGER PRIMARY KEY CHECK(id=1), form_url VARCHAR(2000), no_email_confirmed BOOLEAN NOT NULL DEFAULT FALSE
);
INSERT INTO parent_resources(id) VALUES(1);
ALTER TABLE schools ADD COLUMN admission_plan_url VARCHAR(2000);
ALTER TABLE schools ADD COLUMN admission_plan_year INTEGER CHECK(admission_plan_year BETWEEN 2000 AND 2100);
ALTER TABLE schools ADD COLUMN admission_plan_verified BOOLEAN NOT NULL DEFAULT FALSE;
