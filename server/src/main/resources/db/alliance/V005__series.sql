ALTER TABLE alliance_matches ADD COLUMN series_id uuid;

CREATE INDEX alliance_matches_series_idx ON alliance_matches (series_id) WHERE series_id IS NOT NULL;
