package com.sigme.app.daily.medication.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 복약 칩의 고정 시간대 5개. label은 표시명, displayOrder는 화면 순서다.
 */
@Getter
@RequiredArgsConstructor
public enum MedicationSlot {
    MORNING("아침약", 1),
    NOON("점심약", 2),
    EVENING("저녁약", 3),
    BEDTIME("취침전", 4),
    PRN("필요시", 5);

    private final String label;
    private final int displayOrder;
}
