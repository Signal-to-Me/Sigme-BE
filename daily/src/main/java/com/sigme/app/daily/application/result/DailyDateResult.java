package com.sigme.app.daily.application.result;

import com.sigme.app.daily.checklist.application.ChecklistState;
import com.sigme.app.daily.medication.application.MedicationState;
import java.time.LocalDate;
import java.util.List;

/**
 * 일별 데일리 조회의 애플리케이션 결과.
 *
 * @param recordDate 실제 조회 대상 기록일
 * @param today 요청 기준 현재 데일리 기록일
 * @param earliestRecordDate 최초 선택 가능 기록일(가입일)
 * @param medicationChips 선택 날짜에 표시할 복약 슬롯 상태
 * @param checklistItems 고정 체크리스트 9개 항목 상태
 */
public record DailyDateResult(
        LocalDate recordDate,
        LocalDate today,
        LocalDate earliestRecordDate,
        List<MedicationState> medicationChips,
        List<ChecklistState> checklistItems
) {
    public DailyDateResult {
        medicationChips = List.copyOf(medicationChips);
        checklistItems = List.copyOf(checklistItems);
    }
}
