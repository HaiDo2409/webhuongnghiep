CREATE TABLE feedback_conversations (
 user_id uuid PRIMARY KEY REFERENCES app_users(id) ON DELETE CASCADE,
 status varchar(16) NOT NULL CHECK(status IN ('NEW','IN_PROGRESS','RESOLVED')),
 revision bigint NOT NULL DEFAULT 1,
 last_seq bigint NOT NULL
);
INSERT INTO feedback_conversations(user_id,status,last_seq)
 SELECT DISTINCT ON(user_id) user_id,CASE WHEN sender_role='USER' THEN 'NEW' ELSE 'IN_PROGRESS' END,seq FROM feedback_messages ORDER BY user_id,seq DESC;
CREATE TABLE feedback_chat_reads (
 admin_id uuid NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 user_id uuid NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
 read_seq bigint NOT NULL DEFAULT 0 CHECK(read_seq>=0),
 PRIMARY KEY(admin_id,user_id)
);
CREATE FUNCTION update_feedback_conversation() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 INSERT INTO feedback_conversations(user_id,status,last_seq) VALUES(NEW.user_id,CASE WHEN NEW.sender_role='USER' THEN 'NEW' ELSE 'IN_PROGRESS' END,NEW.seq)
 ON CONFLICT(user_id) DO UPDATE SET
 status=CASE WHEN NEW.sender_role='ADMIN' THEN 'IN_PROGRESS' WHEN feedback_conversations.status='RESOLVED' THEN 'NEW' ELSE feedback_conversations.status END,
 last_seq=GREATEST(feedback_conversations.last_seq,NEW.seq),revision=feedback_conversations.revision+1;
 RETURN NEW;
END $$;
CREATE TRIGGER feedback_message_workflow AFTER INSERT ON feedback_messages FOR EACH ROW EXECUTE FUNCTION update_feedback_conversation();

CREATE INDEX feedback_messages_unread ON feedback_messages(user_id,seq) WHERE sender_role='USER';
