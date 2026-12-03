CREATE TABLE alliance_challenges (
    challenge_id uuid PRIMARY KEY,
    source_match_id uuid NOT NULL REFERENCES alliance_match_results(match_id),
    creator_id varchar(64) NOT NULL,
    source_version bigint NOT NULL,
    goal text NOT NULL,
    public_payload jsonb NOT NULL,
    witness jsonb NOT NULL,
    UNIQUE (source_match_id, creator_id, source_version, goal),
    FOREIGN KEY (source_match_id, creator_id) REFERENCES alliance_match_participants(match_id, player_id),
    FOREIGN KEY (source_match_id, source_version) REFERENCES alliance_match_versions(match_id, state_version)
);
