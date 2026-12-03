CREATE TABLE alliance_guests (
    player_id varchar(64) PRIMARY KEY,
    player_name varchar(20) NOT NULL,
    credential_hash bytea NOT NULL UNIQUE CHECK (octet_length(credential_hash) = 32),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE INDEX alliance_participants_player_idx ON alliance_match_participants(player_id, match_id);
