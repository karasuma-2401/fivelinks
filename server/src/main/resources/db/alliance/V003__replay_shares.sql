CREATE TABLE alliance_replay_shares (
    match_id uuid PRIMARY KEY REFERENCES alliance_match_results(match_id),
    shared_by varchar(64) NOT NULL,
    FOREIGN KEY (match_id, shared_by) REFERENCES alliance_match_participants(match_id, player_id)
);
