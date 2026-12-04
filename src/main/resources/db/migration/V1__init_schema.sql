CREATE TABLE users (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(24) NOT NULL,
    initials VARCHAR(4) NOT NULL,
    simulated BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE expeditions (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    sector VARCHAR(160) NOT NULL,
    day_number INTEGER NOT NULL DEFAULT 1,
    ambient_temp_c DOUBLE PRECISION NOT NULL DEFAULT 32.0,
    started_at TIMESTAMPTZ NOT NULL,
    last_sync_at TIMESTAMPTZ NOT NULL,
    simulated BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE alerts (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(16) NOT NULL,
    sync_state VARCHAR(16) NOT NULL,
    expedition_id UUID NOT NULL REFERENCES expeditions(id),
    rule_id VARCHAR(64),
    type VARCHAR(32) NOT NULL,
    severity VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL,
    title VARCHAR(160) NOT NULL,
    message TEXT NOT NULL,
    recommended_action TEXT,
    source_label VARCHAR(120) NOT NULL,
    acknowledged_at TIMESTAMPTZ,
    resolved_at TIMESTAMPTZ
);
CREATE INDEX idx_alerts_exp_status_sev ON alerts(expedition_id, status, severity, created_at DESC);

CREATE TABLE geo_positions (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(16) NOT NULL,
    sync_state VARCHAR(16) NOT NULL,
    expedition_id UUID NOT NULL REFERENCES expeditions(id),
    entity_id VARCHAR(64) NOT NULL,
    entity_type VARCHAR(24) NOT NULL,
    label VARCHAR(120) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    altitude_m DOUBLE PRECISION,
    accuracy_m DOUBLE PRECISION,
    speed_kmh DOUBLE PRECISION,
    heading_deg DOUBLE PRECISION,
    recorded_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_geo_exp_entity_recorded ON geo_positions(expedition_id, entity_id, recorded_at DESC);

CREATE TABLE health_measurements (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(16) NOT NULL,
    sync_state VARCHAR(16) NOT NULL,
    expedition_id UUID NOT NULL REFERENCES expeditions(id),
    heart_rate_bpm INTEGER NOT NULL,
    body_temp_c DOUBLE PRECISION,
    activity_level VARCHAR(16) NOT NULL,
    hydration_estimate_pct INTEGER,
    fatigue_level INTEGER,
    symptoms JSONB,
    notes TEXT,
    recorded_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_health_exp_recorded ON health_measurements(expedition_id, recorded_at DESC);

CREATE TABLE vigilance_scores (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(16) NOT NULL,
    sync_state VARCHAR(16) NOT NULL,
    expedition_id UUID NOT NULL REFERENCES expeditions(id),
    score INTEGER NOT NULL,
    comp_reaction INTEGER NOT NULL,
    comp_activity INTEGER NOT NULL,
    comp_gait INTEGER NOT NULL,
    comp_alert_resp INTEGER NOT NULL,
    comp_physiology INTEGER NOT NULL,
    timestamp TIMESTAMPTZ NOT NULL,
    immobility_detected BOOLEAN NOT NULL DEFAULT FALSE,
    immobility_minutes INTEGER,
    source_label VARCHAR(120) NOT NULL,
    origin_source VARCHAR(16) NOT NULL
);
CREATE INDEX idx_vigilance_exp_ts ON vigilance_scores(expedition_id, timestamp DESC);

CREATE TABLE resources (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(16) NOT NULL,
    sync_state VARCHAR(16) NOT NULL,
    expedition_id UUID NOT NULL REFERENCES expeditions(id),
    name VARCHAR(120) NOT NULL,
    category VARCHAR(24) NOT NULL,
    quantity DOUBLE PRECISION NOT NULL,
    max_quantity DOUBLE PRECISION NOT NULL,
    min_threshold DOUBLE PRECISION NOT NULL,
    unit VARCHAR(24) NOT NULL,
    daily_consumption DOUBLE PRECISION NOT NULL,
    assumption_note TEXT NOT NULL
);

CREATE TABLE outings (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(16) NOT NULL,
    sync_state VARCHAR(16) NOT NULL,
    expedition_id UUID NOT NULL REFERENCES expeditions(id),
    title VARCHAR(160) NOT NULL,
    duration_hours INTEGER NOT NULL,
    difficulty VARCHAR(16) NOT NULL,
    mode VARCHAR(16) NOT NULL,
    expected_temp_c DOUBLE PRECISION NOT NULL,
    status VARCHAR(16) NOT NULL,
    pack_items JSONB NOT NULL,
    equipment_ready BOOLEAN NOT NULL,
    blocking_issues JSONB NOT NULL,
    started_at TIMESTAMPTZ
);

CREATE TABLE planned_tasks (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(16) NOT NULL,
    sync_state VARCHAR(16) NOT NULL,
    expedition_id UUID NOT NULL REFERENCES expeditions(id),
    title VARCHAR(160) NOT NULL,
    category VARCHAR(16) NOT NULL,
    recurrence VARCHAR(16) NOT NULL,
    due_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(16) NOT NULL,
    priority VARCHAR(16) NOT NULL,
    steps JSONB NOT NULL,
    proof_note TEXT,
    completed_at TIMESTAMPTZ
);

CREATE TABLE robots (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(16) NOT NULL,
    sync_state VARCHAR(16) NOT NULL,
    expedition_id UUID NOT NULL REFERENCES expeditions(id),
    robot_name VARCHAR(32) NOT NULL UNIQUE,
    role VARCHAR(160) NOT NULL,
    battery_pct INTEGER NOT NULL,
    operational_status VARCHAR(16) NOT NULL,
    last_communication_at TIMESTAMPTZ NOT NULL,
    available_sensors JSONB NOT NULL,
    warnings JSONB NOT NULL,
    snake_detection_note TEXT,
    assistance_state VARCHAR(16) NOT NULL DEFAULT 'IDLE'
);

CREATE TABLE robot_telemetry (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(16) NOT NULL,
    sync_state VARCHAR(16) NOT NULL,
    expedition_id UUID NOT NULL REFERENCES expeditions(id),
    robot_name VARCHAR(32) NOT NULL,
    battery_pct INTEGER NOT NULL,
    speed_kmh DOUBLE PRECISION NOT NULL,
    internal_temp_c DOUBLE PRECISION NOT NULL,
    signal_strength_pct INTEGER NOT NULL,
    sector VARCHAR(120) NOT NULL,
    snake_alert_detected BOOLEAN,
    recorded_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_robot_telemetry_name_ts ON robot_telemetry(robot_name, recorded_at DESC);

CREATE TABLE emergency_events (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(16) NOT NULL,
    sync_state VARCHAR(16) NOT NULL,
    expedition_id UUID NOT NULL REFERENCES expeditions(id),
    sos_state VARCHAR(24) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    reason TEXT NOT NULL,
    activated_at TIMESTAMPTZ NOT NULL,
    transmitted_at TIMESTAMPTZ,
    acknowledged_at TIMESTAMPTZ,
    acknowledged_by VARCHAR(120)
);

CREATE TABLE assistance_messages (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(16) NOT NULL,
    sync_state VARCHAR(16) NOT NULL,
    expedition_id UUID NOT NULL REFERENCES expeditions(id),
    sender_role VARCHAR(24) NOT NULL,
    sender_name VARCHAR(120) NOT NULL,
    content TEXT NOT NULL,
    delivery_state VARCHAR(16) NOT NULL,
    sent_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE processed_sync_items (
    queue_item_id VARCHAR(128) PRIMARY KEY,
    entity_type VARCHAR(32) NOT NULL,
    entity_id VARCHAR(64) NOT NULL,
    action VARCHAR(16) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY,
    actor_email VARCHAR(180),
    actor_role VARCHAR(24),
    action VARCHAR(64) NOT NULL,
    target_type VARCHAR(64),
    target_id VARCHAR(64),
    details TEXT,
    created_at TIMESTAMPTZ NOT NULL
);
