INSERT INTO daily_item (item_code, category, default_label, display_order)
VALUES
    ('MORNING', 'MEDICATION', '아침약', 1),
    ('NOON', 'MEDICATION', '점심약', 2),
    ('EVENING', 'MEDICATION', '저녁약', 3),
    ('BEDTIME', 'MEDICATION', '취침전', 4),
    ('PRN', 'MEDICATION', '필요시', 5),
    ('SLEEP_6H', 'ROUTINE', '6시간 이상 수면', 1),
    ('MEAL_ADEQUATE', 'ROUTINE', '적절한 양의 식사', 2),
    ('HYGIENE_BASIC', 'ROUTINE', '적당한 위생', 3),
    ('FOCUS_BALANCED', 'ROUTINE', '과부족 없는 집중', 4),
    ('RELATION_STABLE', 'ROUTINE', '안정적인 관계', 5),
    ('WALK_EXERCISE', 'ROUTINE', '산책이나 운동', 6),
    ('APPETITE_SPENDING', 'DEVIATION', '식욕/소비욕', 7),
    ('DOPAMINE', 'DEVIATION', '도파민', 8),
    ('LIBIDO', 'DEVIATION', '성욕', 9);
