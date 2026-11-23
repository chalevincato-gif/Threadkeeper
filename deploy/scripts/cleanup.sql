-- Operator maintenance under restricted runtime role; no application records are deleted.
delete from tk_auth.login_attempts where expires_at<clock_timestamp();
delete from tk_auth.sessions where created_at<clock_timestamp()-interval '24 hours' or last_seen_at<clock_timestamp()-interval '1 hour';
delete from tk_auth.rate_limits where window_start<clock_timestamp()-interval '48 hours';
delete from tk_auth.export_limits where next_allowed_at<clock_timestamp()-interval '48 hours';
