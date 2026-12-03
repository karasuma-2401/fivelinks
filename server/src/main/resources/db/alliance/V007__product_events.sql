CREATE TABLE alliance_product_events (
    source varchar(6) NOT NULL CHECK (source IN ('server', 'client')),
    event_id varchar(128) NOT NULL,
    name varchar(48) NOT NULL,
    context varchar(24) NOT NULL,
    build_id varchar(80) NOT NULL,
    ruleset_id text NOT NULL,
    ruleset_version integer NOT NULL,
    content_id varchar(64),
    step integer,
    recorded_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (source, event_id)
);
CREATE INDEX alliance_product_events_recorded ON alliance_product_events (recorded_at);
