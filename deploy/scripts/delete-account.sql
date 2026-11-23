-- Operator-only, after verified ownership and explicit deletion consent. Never auto-run.
-- psql -X -v ON_ERROR_STOP=1 -v user_id=<UUID> -v confirmation=<same-UUID> -f delete-account.sql
\set ON_ERROR_STOP on
select current_database() ~ '^threadkeeper_public_[a-z0-9_]+$' and :'user_id'::uuid=:'confirmation'::uuid as allowed \gset
\if :allowed
begin;
select id from tk_auth.users where id=:'user_id'::uuid for update;
delete from tk_auth.sessions where user_id=:'user_id'::uuid;
delete from tk_data.reward_claims where owner_id=:'user_id'::uuid;
delete from tk_data.reward_choices where owner_id=:'user_id'::uuid;
delete from tk_data.reward_milestones where owner_id=:'user_id'::uuid;
delete from tk_data.academic_milestones where owner_id=:'user_id'::uuid;
delete from tk_data.academic_courses where owner_id=:'user_id'::uuid;
delete from tk_data.academic_semesters where owner_id=:'user_id'::uuid;
delete from tk_data.focus_session_segments where owner_id=:'user_id'::uuid;
delete from tk_data.focus_sessions where owner_id=:'user_id'::uuid;
delete from tk_data.dependencies where owner_id=:'user_id'::uuid;
delete from tk_data.waiting_items where owner_id=:'user_id'::uuid;
delete from tk_data.friction_obstacles where owner_id=:'user_id'::uuid;
delete from tk_data.whatif_comparisons where owner_id=:'user_id'::uuid;
delete from tk_data.schedule_event_exceptions where owner_id=:'user_id'::uuid;
delete from tk_data.schedule_events where owner_id=:'user_id'::uuid;
delete from tk_data.commitment_completion_events where owner_id=:'user_id'::uuid;
delete from tk_data.commitment_study_events where owner_id=:'user_id'::uuid;
delete from tk_data.commitments where owner_id=:'user_id'::uuid;
delete from tk_data.commitment_owners where owner_id=:'user_id'::uuid;
delete from tk_auth.export_limits where user_id=:'user_id'::uuid;
delete from tk_auth.rate_limits where bucket in('account:'||:'user_id','expensive:'||:'user_id');
delete from tk_auth.users where id=:'user_id'::uuid;
set constraints all immediate;
commit;
\else
\echo 'Refused: explicit matching UUIDs and public-product database required'
\quit 2
\endif
