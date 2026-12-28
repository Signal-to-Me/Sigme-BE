package com.sigme.app.daily.application.result;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

/**
 * 주간 달력의 애플리케이션 조회 결과.
 *
 * @param weekStartDate 조회 주의 월요일
 * @param weekEndDate 조회 주의 일요일
 * @param canGoPreviousWeek 조회 주가 가입 주보다 뒤여서 이전 주 이동이 가능하면 true
 * @param canGoNextWeek 조회 주가 현재 주보다 앞서서 다음 주 이동이 가능하면 true
 * @param days 월요일부터 일요일까지 순서대로 정렬된 7일의 상태
 */
public record DailyWeekResult(
        @Schema(description = "조회 주의 월요일")
        LocalDate weekStartDate,
        @Schema(description = "조회 주의 일요일")
        LocalDate weekEndDate,
        @Schema(description = "이전 주 이동 가능 여부")
        boolean canGoPreviousWeek,
        @Schema(description = "다음 주 이동 가능 여부")
        boolean canGoNextWeek,
        @Schema(description = "월요일부터 일요일까지 7일")
        List<Day> days
) {
    public DailyWeekResult {
        days = List.copyOf(days);
    }

    /**
     * 주간 달력에서 날짜 하나를 표시하는 정보.
     *
     * @param date 해당 날짜
     * @param hasRecord 복약 또는 체크리스트 중 하나 이상 체크된 상태이면 true
     * @param selectable 가입일~현재 기록일 범위 내 선택 가능하면 true
     * @param today 현재 데일리 기록일과 같으면 true
     */
    public record Day(
            @Schema(description = "각 달력 셀의 날짜")
            LocalDate date,
            @Schema(description = "해당 날짜에 실제 체크된 항목이 있는지")
            boolean hasRecord,
            @Schema(description = "가입일부터 현재 기록일까지 선택 가능")
            boolean selectable,
            @Schema(description = "현재 데일리 기록일과 같은 날짜인지")
            boolean today
    ) {}
}
