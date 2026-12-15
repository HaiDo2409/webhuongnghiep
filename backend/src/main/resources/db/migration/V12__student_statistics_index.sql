CREATE INDEX quiz_results_stats_date_idx ON quiz_results(created_at,user_id,quiz_version_id)
 WHERE deleted_at IS NULL AND user_id IS NOT NULL;
