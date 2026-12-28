package com.sigme.app.daily.presentation;

import io.swagger.v3.oas.annotations.media.Schema;

import com.sigme.app.daily.application.result.DailyDateResult;
import com.sigme.app.daily.checklist.application.ChecklistState;
import com.sigme.app.daily.checklist.domain.ChecklistCategory;
import com.sigme.app.daily.medication.application.MedicationState;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * 일별 데일리 HTTP 조회 응답.
 *
 * @param recordDate 실제 조회 기록일
 * @param today 요청의 기준 기록일
 * @param earliestRecordDate 최초 선택 가능 기록일
 * @param medicationChips 표시할 복약 칩 조회 상태
 * @param checklistItems 고정 체크리스트 9개 조회 상태
 */
public record GetDailyCheckResponse(
        @Schema(description = "선택한 데일리 기록일")
        LocalDate recordDate,
        @Schema(description = "요청 기준 현재 기록일")
        LocalDate today,
        @Schema(description = "최초 선택 가능 기록일(가입일)")
        LocalDate earliestRecordDate,
        @Schema(description = "선택 날짜의 복약 칩")
        List<MedicationChipResponse> medicationChips,
        @Schema(description = "공통 체크리스트 9개")
        List<ChecklistItemResponse> checklistItems
) {
    /**
     * 서비스가 반환한 일별 결과를 HTTP 응답으로 변환한다.
     *
     * @param result 일별 애플리케이션 결과
     * @return 클라이언트 응답 DTO
     */
    public static GetDailyCheckResponse from(DailyDateResult result) {
        return new GetDailyCheckResponse(
                result.recordDate(),
                result.today(),
                result.earliestRecordDate(),
                result.medicationChips().stream().map(MedicationChipResponse::from).toList(),
                result.checklistItems().stream().map(ChecklistItemResponse::from).toList()
        );
    }

    /**
     * 클라이언트에 반환할 복약 칩 하나의 상태.
     *
     * @param slotCode 복약 슬롯 문자열 코드
     * @param label 표시명
     * @param displayOrder 표시 순서
     * @param checked 체크 상태
     * @param checkedAt 체크 시각; 미체크 시 null
     */
    public record MedicationChipResponse(
            @Schema(description = "복약 슬롯 코드")
            String slotCode,
            @Schema(description = "화면 표시명")
            String label,
            @Schema(description = "표시 순서")
            int displayOrder,
            @Schema(description = "체크 상태")
            boolean checked,
            @Schema(description = "실제 체크 시각. 미체크면 null")
            Instant checkedAt
    ) {
        /**
         * 복약 상태를 HTTP 응답의 칩 정보로 변환한다.
         *
         * @param state 복약 서비스의 조회 상태
         * @return 복약 칩 응답
         */
        public static MedicationChipResponse from(MedicationState state) {
            return new MedicationChipResponse(
                    state.slotCode().toString(),
                    state.label(),
                    state.displayOrder(),
                    state.checked(),
                    state.checkedAt()
            );
        }
    }

    /**
     * 클라이언트에 반환할 체크리스트 항목 하나의 상태.
     *
     * @param itemCode 체크리스트 항목 코드
     * @param groupCode ROUTINE 또는 DEVIATION 그룹
     * @param label 표시명
     * @param displayOrder 표시 순서
     * @param checked 체크 상태
     * @param checkedAt 체크 시각; 미체크 시 null
     */
    public record ChecklistItemResponse(
            @Schema(description = "체크리스트 항목 코드")
            String itemCode,
            @Schema(description = "ROUTINE 또는 DEVIATION")
            ChecklistCategory groupCode,
            @Schema(description = "화면 표시명")
            String label,
            @Schema(description = "표시 순서")
            int displayOrder,
            @Schema(description = "체크 상태")
            boolean checked,
            @Schema(description = "실제 체크 시각. 미체크면 null")
            Instant checkedAt
    ) {
        /**
         * 체크리스트 상태를 HTTP 응답으로 변환한다.
         *
         * @param state 체크리스트 서비스의 조회 상태
         * @return 체크리스트 항목 응답
         */
        public static ChecklistItemResponse from(ChecklistState state) {
            return new ChecklistItemResponse(
                    state.itemCode(),
                    state.category(),
                    state.label(),
                    state.displayOrder(),
                    state.checked(),
                    state.checkedAt());
        }
    }
}
