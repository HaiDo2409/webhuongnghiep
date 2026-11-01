CREATE TABLE admission_score_rules (
 id uuid PRIMARY KEY, school_id uuid NOT NULL REFERENCES schools(id), method varchar(16) NOT NULL CHECK(method IN ('THPT','APTITUDE','THINKING')),
 admission_year integer NOT NULL CHECK(admission_year BETWEEN 2000 AND 2100), name varchar(200) NOT NULL,
 definition jsonb NOT NULL, status varchar(12) NOT NULL DEFAULT 'DRAFT' CHECK(status IN ('DRAFT','PUBLISHED','ARCHIVED')),
 revision bigint NOT NULL DEFAULT 1, created_at timestamptz NOT NULL DEFAULT now(), published_at timestamptz
);
CREATE UNIQUE INDEX admission_rule_one_public ON admission_score_rules(school_id,method,admission_year,lower(name)) WHERE status='PUBLISHED';
