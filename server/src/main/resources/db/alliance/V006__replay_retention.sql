ALTER TABLE alliance_matches ADD COLUMN replay_expired_at timestamptz;
ALTER TABLE alliance_match_versions ALTER COLUMN snapshot DROP NOT NULL;
ALTER TABLE alliance_challenges ALTER COLUMN public_payload DROP NOT NULL;
ALTER TABLE alliance_challenges ALTER COLUMN witness DROP NOT NULL;
CREATE INDEX alliance_result_retention ON alliance_match_results (finished_at, match_id);
