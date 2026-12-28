package com.sigme.app.daily.checklist.application;

import com.sigme.app.daily.checklist.domain.ChecklistCategory;
import com.sigme.app.daily.checklist.domain.ChecklistItem;
import com.sigme.app.daily.checklist.domain.ChecklistRecord;

import java.time.Instant;

/**
 * 체크리스트 항목 하나의 조회 상태.
 *
 * @param itemCode 체크리스트 항목 코드
 * @param category ROUTINE 또는 DEVIATION 그룹
 * @param label 화면에 표시할 항목명
 * @param displayOrder 항목 표시 순서
 * @param checked 체크 상태
 * @param checkedAt 체크 시각; 미체크이면 null
 */
public record ChecklistState(
        String itemCode,
        ChecklistCategory category,
        String label,
        int displayOrder,
        boolean checked,
        Instant checkedAt
) {
    /**
     * 기록이 없는 고정 항목의 미체크 상태 DTO를 만든다.
     *
     * @param item 공통 체크리스트 마스터 항목
     * @return 미체크 조회 상태(기록 행을 만들지 않음)
     */
    public static ChecklistState of(ChecklistItem item) {
        return new ChecklistState(
                item.getItemCode(),
                item.getCategory(),
                item.getDefaultLabel(),
                item.getDisplayOrder(),
                false,
                null
        );
    }

    /**
     * 저장된 체크 기록과 항목 정보를 조회 DTO로 변환한다.
     *
     * @param record 해당 회원·기록일의 체크리스트 기록
     * @return 기록된 체크 여부와 시각을 담은 조회 상태
     */
    public static ChecklistState from(ChecklistRecord record) {
        ChecklistItem item = record.getItem();
        return new ChecklistState(
                record.getItemCode(),
                item.getCategory(),
                item.getDefaultLabel(),
                item.getDisplayOrder(),
                record.isChecked(),
                record.getCheckedAt()
        );
    }
}
