CREATE TABLE medication_setting_history (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id UUID NOT NULL,
    effective_date DATE NOT NULL,
    enabled_slots JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_medication_setting_history_user_date UNIQUE (user_id, effective_date),
    CONSTRAINT ck_medication_setting_history_slots CHECK (
        jsonb_typeof(enabled_slots) = 'array'
        AND enabled_slots <@ '["MORNING","NOON","EVENING","BEDTIME","PRN"]'::jsonb
        AND jsonb_array_length(enabled_slots) <= 5
    )
);

-- 기존 테이블은 슬롯별 최신 설정만 갖고 있다. 과거 설정을 추측하지 않는다.
-- 마지막 설정 변경이 속한 데일리 기록일(한국 시간 새벽 5시 기준)에 초기 스냅샷을 보존한다.
INSERT INTO medication_setting_history (user_id, effective_date, enabled_slots, created_at, updated_at)
SELECT user_id,
       ((MAX(updated_at) AT TIME ZONE 'Asia/Seoul') - INTERVAL '5 hours')::date,
       COALESCE(jsonb_agg(slot_code ORDER BY slot_code) FILTER (WHERE enabled), '[]'::jsonb),
       MIN(created_at),
       MAX(updated_at)
FROM medication_setting
GROUP BY user_id;

DROP TABLE medication_setting;
