CREATE TABLE alliance_journal_writer (
    singleton boolean PRIMARY KEY CHECK (singleton),
    generation bigint NOT NULL CHECK (generation > 0)
);

CREATE TABLE alliance_matches (
    match_id uuid PRIMARY KEY,
    room_code varchar(12) NOT NULL,
    ruleset_id text NOT NULL,
    ruleset_version integer NOT NULL,
    state_version bigint NOT NULL CHECK (state_version >= 0),
    status text NOT NULL CHECK (status IN ('ACTIVE', 'FINISHED', 'ABORTED')),
    started_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE TABLE alliance_match_versions (
    match_id uuid NOT NULL REFERENCES alliance_matches(match_id),
    state_version bigint NOT NULL,
    turn_number integer NOT NULL,
    cause text NOT NULL,
    actor_id varchar(64),
    snapshot jsonb NOT NULL,
    events jsonb NOT NULL,
    recorded_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (match_id, state_version)
);

CREATE TABLE alliance_match_participants (
    match_id uuid NOT NULL REFERENCES alliance_matches(match_id),
    player_id varchar(64) NOT NULL,
    seat integer NOT NULL CHECK (seat BETWEEN 0 AND 3),
    team text NOT NULL,
    PRIMARY KEY (match_id, player_id),
    UNIQUE (match_id, seat)
);

CREATE TABLE alliance_command_receipts (
    match_id uuid NOT NULL REFERENCES alliance_matches(match_id),
    actor_id varchar(64) NOT NULL,
    command_id varchar(64) NOT NULL,
    state_version bigint NOT NULL,
    payload_hash bytea NOT NULL,
    payload jsonb NOT NULL,
    error text,
    PRIMARY KEY (match_id, actor_id, command_id),
    FOREIGN KEY (match_id, actor_id) REFERENCES alliance_match_participants(match_id, player_id),
    FOREIGN KEY (match_id, state_version) REFERENCES alliance_match_versions(match_id, state_version)
);

CREATE TABLE alliance_match_results (
    match_id uuid PRIMARY KEY,
    state_version bigint NOT NULL,
    winner_team text,
    reason text NOT NULL,
    no_contest boolean NOT NULL,
    finished_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (NOT no_contest OR winner_team IS NULL),
    FOREIGN KEY (match_id, state_version) REFERENCES alliance_match_versions(match_id, state_version)
);

CREATE TABLE alliance_journal_commits (
    write_id uuid PRIMARY KEY,
    match_id uuid NOT NULL REFERENCES alliance_matches(match_id)
);
