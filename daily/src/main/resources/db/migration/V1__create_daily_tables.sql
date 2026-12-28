CREATE TABLE daily_item (
    item_code VARCHAR(50) PRIMARY KEY,
    category VARCHAR(20) NOT NULL,
    default_label VARCHAR(100) NOT NULL,
    display_order SMALLINT NOT NULL,
    CONSTRAINT ck_daily_item_category CHECK (category IN ('MEDICATION', 'ROUTINE', 'DEVIATION')),
    CONSTRAINT ck_daily_item_order CHECK (display_order > 0),
    CONSTRAINT uk_daily_item_order UNIQUE (category, display_order)
);

CREATE TABLE daily_check_record (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id UUID NOT NULL,
    record_date DATE NOT NULL,
    item_code VARCHAR(50) NOT NULL,
    is_checked BOOLEAN NOT NULL DEFAULT FALSE,
    checked_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_daily_record_item FOREIGN KEY (item_code) REFERENCES daily_item(item_code) ON DELETE RESTRICT,
    CONSTRAINT uk_daily_record_user_date_item UNIQUE (user_id, record_date, item_code),
    CONSTRAINT ck_daily_record_checked_at CHECK (is_checked = (checked_at IS NOT NULL))
);
