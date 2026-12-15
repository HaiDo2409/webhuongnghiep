CREATE TABLE feedback_messages (
 seq BIGSERIAL PRIMARY KEY,
 id uuid NOT NULL UNIQUE,
 user_id uuid NOT NULL REFERENCES app_users(id),
 sender_id uuid NOT NULL REFERENCES app_users(id),
 sender_role varchar(5) NOT NULL CHECK (sender_role IN ('USER','ADMIN')),
 body varchar(4000) NOT NULL CHECK (length(trim(body)) > 0),
 legacy_subject varchar(160),
 created_at timestamptz NOT NULL DEFAULT now(),
 request_id uuid,
 UNIQUE(sender_id,request_id)
);
CREATE INDEX feedback_messages_owner_seq ON feedback_messages(user_id,seq DESC);
INSERT INTO feedback_messages(id,user_id,sender_id,sender_role,body,legacy_subject,created_at)
SELECT id,user_id,sender_id,sender_role,body,legacy_subject,created_at FROM (
 SELECT md5(id::text||':question')::uuid AS id,user_id,user_id AS sender_id,'USER' AS sender_role,question AS body,subject AS legacy_subject,created_at FROM feedback_questions
 UNION ALL
 SELECT md5(id::text||':answer')::uuid,user_id,answered_by,'ADMIN',answer,NULL,answered_at FROM feedback_questions WHERE answer IS NOT NULL
) old_messages ORDER BY created_at,(sender_role='ADMIN'),id;
