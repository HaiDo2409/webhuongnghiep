ALTER TABLE feedback_chat_reads
 ADD COLUMN hidden_through_seq bigint NOT NULL DEFAULT 0 CHECK (hidden_through_seq >= 0);
