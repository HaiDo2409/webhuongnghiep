ALTER TABLE quiz_results ADD COLUMN attempt_id UUID;
CREATE UNIQUE INDEX quiz_result_owner_attempt ON quiz_results(user_id,attempt_id)
 WHERE user_id IS NOT NULL AND attempt_id IS NOT NULL;
