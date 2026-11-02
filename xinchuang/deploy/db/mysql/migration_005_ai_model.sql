CREATE TABLE IF NOT EXISTS t_ai_model (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    provider VARCHAR(50) NOT NULL,
    model_type VARCHAR(50) NOT NULL,
    endpoint VARCHAR(500),
    api_key VARCHAR(500),
    max_tokens INT,
    temperature DOUBLE,
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

INSERT IGNORE INTO t_ai_model (id, tenant_id, name, provider, model_key, enabled, sort_order) VALUES (1, 1, 'gpt-4', 'openai', 'gpt-4', 1, 0);
