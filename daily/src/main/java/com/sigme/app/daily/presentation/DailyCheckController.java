package com.sigme.app.daily.presentation;

import com.sigme.app.daily.application.DailyCheckService;
import com.sigme.app.daily.application.result.DailyWeekResult;
import com.sigme.app.daily.application.result.ItemCheckedResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;

/**
 * 일별·주간 조회와 항목 체크·해제 요청을 데일리 서비스에 전달하는 HTTP 진입점.
 */
@Tag(name = "Daily", description = "일별·주간 조회 및 체크 저장")
@RestController
@RequestMapping("/api/daily")
@RequiredArgsConstructor
public class DailyCheckController {
    private final DailyCheckService dailyCheckService;
    private final DailyActorResolver actorResolver;

    /**
     * GET /api/daily: 선택 날짜의 일별 상태를 조회한다.
     *
     * @param principal 인증 주체
     * @param date 선택 기록일; 생략 시 서비스에서 오늘로 처리
     * @return 날짜 정보, 복약 칩, 고정 체크리스트 상태를 담은 응답
     */
    @Operation(summary = "일별 데일리 조회", description = "선택 날짜의 복약 칩과 체크리스트 9개를 반환한다.")
    @GetMapping
    public GetDailyCheckResponse getDaily(@Parameter(hidden = true) Principal principal,
            @Parameter(description = "선택 날짜. 생략 시 오늘 또는 현재 주", example = "2026-12-27") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return GetDailyCheckResponse.from(dailyCheckService.getDaily(actorResolver.resolve(principal), date));
    }

    /**
     * GET /api/daily/week: 선택 날짜가 속한 주의 달력 상태를 조회한다.
     *
     * @param principal 인증 주체
     * @param date 주간 조회 기준 날짜; 생략 시 현재 주
     * @return 주간 시작·종료일, 날짜별 점·선택 가능 여부 및 이동 가능 여부
     */
    @Operation(summary = "주간 데일리 조회", description = "월요일부터 일요일까지 체크 기록 점과 선택 가능 여부를 반환한다.")
    @GetMapping("/week")
    public DailyWeekResult getWeek(@Parameter(hidden = true) Principal principal,
            @Parameter(description = "선택 날짜. 생략 시 오늘 또는 현재 주", example = "2026-12-27") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return dailyCheckService.getWeek(actorResolver.resolve(principal), date);
    }

    /**
     * PUT /api/daily/{recordDate}/items/{itemCode}: 항목의 목표 체크 상태를 저장한다.
     *
     * @param principal 인증 주체
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @param itemCode 복약 슬롯 또는 체크리스트 항목 코드
     * @param request 목표 체크 상태와 실제 탭 시각을 담은 요청 본문
     * @return 확정 체크 여부·시각 및 날짜 전체의 기록 여부
     */
    @Operation(summary = "체크·해제 저장", description = "항목의 목표 체크 상태를 저장하고 해당 날짜 전체의 기록 여부를 반환한다.")
    @PutMapping("/{recordDate}/items/{itemCode}")
    public ItemCheckedResult setChecked(@Parameter(hidden = true) Principal principal,
            @Parameter(description = "수정할 데일리 기록일", example = "2026-12-27") @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate recordDate,
            @Parameter(description = "복약 슬롯 또는 체크리스트 코드", example = "SLEEP_6H") @PathVariable String itemCode, @Valid @RequestBody CheckRequest request) {
        return dailyCheckService.setChecked(actorResolver.resolve(principal), recordDate, itemCode,
                request.checked(), request.tappedAt());
    }
}
