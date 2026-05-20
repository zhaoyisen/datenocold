CREATE TABLE IF NOT EXISTS user_profile (
    user_id VARCHAR(64) PRIMARY KEY,
    nickname VARCHAR(120) NOT NULL,
    dating_style VARCHAR(200) NOT NULL,
    city VARCHAR(120) NOT NULL,
    preferred_tone VARCHAR(240) NOT NULL,
    membership_status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS person_profile (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    alias VARCHAR(120) NOT NULL,
    relationship_stage VARCHAR(120) NOT NULL,
    personality_tags VARCHAR(300) NOT NULL,
    likes_text TEXT NOT NULL,
    dislikes_text TEXT NOT NULL,
    talked_topics TEXT NOT NULL,
    next_topics TEXT NOT NULL,
    notes TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_person_profile_user ON person_profile(user_id);

CREATE TABLE IF NOT EXISTS date_record (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    person_id VARCHAR(64) NOT NULL,
    person_alias VARCHAR(120) NOT NULL,
    location VARCHAR(240) NOT NULL,
    result_summary TEXT NOT NULL,
    next_action TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_date_record_user ON date_record(user_id);

CREATE TABLE IF NOT EXISTS ai_generation (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    type VARCHAR(64) NOT NULL,
    title VARCHAR(160) NOT NULL,
    input_summary TEXT NOT NULL,
    output_content TEXT NOT NULL,
    is_favorite BOOLEAN NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_ai_generation_user ON ai_generation(user_id);

CREATE TABLE IF NOT EXISTS favorite (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    target_type VARCHAR(64) NOT NULL,
    title VARCHAR(160) NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_favorite_user ON favorite(user_id);

CREATE TABLE IF NOT EXISTS audit_event (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    risk_level VARCHAR(32) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    input_digest VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_audit_event_created ON audit_event(created_at);

CREATE TABLE IF NOT EXISTS usage_quota (
    user_id VARCHAR(64) NOT NULL,
    day_key VARCHAR(16) NOT NULL,
    used_count INT NOT NULL,
    PRIMARY KEY (user_id, day_key)
);

CREATE TABLE IF NOT EXISTS user_credit (
    user_id VARCHAR(64) PRIMARY KEY,
    balance INT NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS official_model_config (
    id VARCHAR(64) PRIMARY KEY,
    display_name VARCHAR(120) NOT NULL,
    base_url VARCHAR(500) NOT NULL,
    model_name VARCHAR(160) NOT NULL,
    thinking_model_name VARCHAR(160) NOT NULL,
    api_key TEXT NOT NULL,
    supports_thinking BOOLEAN NOT NULL,
    credit_cost INT NOT NULL,
    enabled BOOLEAN NOT NULL,
    description TEXT NOT NULL,
    sort_order INT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_official_model_enabled_sort ON official_model_config(enabled, sort_order);
