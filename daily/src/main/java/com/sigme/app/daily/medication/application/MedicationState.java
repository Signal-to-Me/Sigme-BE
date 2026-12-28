package com.sigme.app.daily.medication.application;

import com.sigme.app.daily.medication.domain.MedicationSlot;
import com.sigme.app.daily.medication.domain.MedicationRecord;
import java.time.Instant;

/**
 * 복약 칩 하나의 조회 상태.
 *
 * @param slotCode 복약 시간대 코드
 * @param label 화면에 표시할 복약명
 * @param displayOrder 복약 칩 표시 순서
 * @param checked 체크 상태
 * @param checkedAt 체크 시각; 미체크이면 null
 */
public record MedicationState(
        MedicationSlot slotCode,
        String label,
        int displayOrder,
        boolean checked,
        Instant checkedAt
) {
    /**
     * 기록이 없는 활성 슬롯의 미체크 상태 DTO를 만든다.
     *
     * @param slot 복약 시간대 코드
     * @return 미체크 조회 상태(기록 행을 만들지 않음)
     */
    public static MedicationState of(MedicationSlot slot) {
        return new MedicationState(
                slot,
                slot.getLabel(),
                slot.getDisplayOrder(),
                false,
                null
        );
    }

    /**
     * 저장된 복약 기록을 조회 DTO로 변환한다.
     *
     * @param record 해당 회원·기록일의 복약 기록
     * @return 기록된 체크 여부와 시각을 담은 조회 상태
     */
    public static MedicationState from(MedicationRecord record) {
        MedicationSlot slot = record.getSlot();
        return new MedicationState(
                slot,
                slot.getLabel(),
                slot.getDisplayOrder(),
                record.isChecked(),
                record.getCheckedAt()
        );
    }
}
