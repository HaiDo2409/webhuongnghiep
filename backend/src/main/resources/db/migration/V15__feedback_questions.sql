CREATE TABLE feedback_questions (
 id uuid PRIMARY KEY,
 user_id uuid NOT NULL REFERENCES app_users(id),
 subject varchar(160) NOT NULL CHECK (length(trim(subject)) > 0),
 question varchar(4000) NOT NULL CHECK (length(trim(question)) > 0),
 created_at timestamptz NOT NULL DEFAULT now(),
 answer varchar(4000),
 answered_by uuid REFERENCES app_users(id),
 answered_at timestamptz,
 CHECK ((answer IS NULL AND answered_by IS NULL AND answered_at IS NULL) OR
        (length(trim(answer)) > 0 AND answered_by IS NOT NULL AND answered_at IS NOT NULL))
);
CREATE INDEX feedback_owner_created ON feedback_questions(user_id, created_at DESC, id);
CREATE INDEX feedback_pending_created ON feedback_questions((answer IS NULL), created_at DESC, id);
