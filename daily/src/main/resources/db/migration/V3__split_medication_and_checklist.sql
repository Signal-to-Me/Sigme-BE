CREATE TABLE medication_setting (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id UUID NOT NULL,
    slot_code VARCHAR(20) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_medication_setting_user_slot UNIQUE (user_id, slot_code),
    CONSTRAINT ck_medication_setting_slot CHECK (slot_code IN ('MORNING', 'NOON', 'EVENING', 'BEDTIME', 'PRN'))
);

CREATE TABLE medication_record (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id UUID NOT NULL,
    record_date DATE NOT NULL,
    slot_code VARCHAR(20) NOT NULL,
    is_checked BOOLEAN NOT NULL DEFAULT FALSE,
    checked_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_medication_record_user_date_slot UNIQUE (user_id, record_date, slot_code),
    CONSTRAINT ck_medication_record_slot CHECK (slot_code IN ('MORNING', 'NOON', 'EVENING', 'BEDTIME', 'PRN')),
    CONSTRAINT ck_medication_record_checked_at CHECK (is_checked = (checked_at IS NOT NULL))
);

-- Preserve historical medication records before removing their former master entries.
INSERT INTO medication_setting (user_id, slot_code, enabled)
SELECT DISTINCT r.user_id, r.item_code, TRUE
FROM daily_check_record r JOIN daily_item i ON i.item_code = r.item_code
WHERE i.category = 'MEDICATION';

INSERT INTO medication_record (user_id, record_date, slot_code, is_checked, checked_at, created_at, updated_at)
SELECT r.user_id, r.record_date, r.item_code, r.is_checked, r.checked_at, r.created_at, r.updated_at
FROM daily_check_record r JOIN daily_item i ON i.item_code = r.item_code
WHERE i.category = 'MEDICATION';

DELETE FROM daily_check_record WHERE item_code IN (SELECT item_code FROM daily_item WHERE category = 'MEDICATION');
DELETE FROM daily_item WHERE category = 'MEDICATION';

ALTER TABLE daily_item RENAME TO checklist_item;
ALTER TABLE daily_check_record RENAME TO checklist_record;
ALTER TABLE checklist_item DROP CONSTRAINT ck_daily_item_category;
ALTER TABLE checklist_item ADD CONSTRAINT ck_checklist_category CHECK (category IN ('ROUTINE', 'DEVIATION'));
ALTER TABLE checklist_item RENAME CONSTRAINT uk_daily_item_order TO uk_checklist_item_order;
