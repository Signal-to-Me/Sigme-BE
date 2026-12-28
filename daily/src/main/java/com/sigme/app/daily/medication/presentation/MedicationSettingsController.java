package com.sigme.app.daily.medication.presentation;

import com.sigme.app.daily.presentation.DailyActorResolver;
import com.sigme.app.daily.medication.application.MedicationService;
import com.sigme.app.daily.medication.domain.MedicationSlot;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Set;

/**
 * 현재 기록일의 복약 활성 슬롯을 조회하고 전체 설정을 교체하는 HTTP 진입점.
 */
@Tag(name = "Medication settings", description = "복약 활성 슬롯 설정")
@RestController
@RequestMapping("/api/daily/medication/settings")
@RequiredArgsConstructor
public class MedicationSettingsController {
    private final DailyActorResolver actorResolver;
    private final MedicationService medicationService;

    /**
     * GET /api/daily/medication/settings: 활성 복약 슬롯을 조회한다.
     *
     * @param principal 인증 주체
     * @return 정렬된 활성 슬롯 목록
     */
    @Operation(summary = "복약 설정 조회", description = "현재 기록일에 적용되는 활성 슬롯 목록을 반환한다.")
    @GetMapping
    public SettingsResponse getSettings(@Parameter(hidden = true) Principal principal) {
        return new SettingsResponse(medicationService.getEnabledSlots(actorResolver.resolve(principal).userId()));
    }

    /**
     * PUT /api/daily/medication/settings: 활성 슬롯 전체를 교체한다.
     *
     * @param principal 인증 주체
     * @param request 선택한 활성 슬롯 전체 집합을 담은 요청 본문
     * @return 변경 후 활성 슬롯 목록
     */
    @Operation(summary = "복약 설정 변경", description = "활성 슬롯 전체를 교체한다. 빈 배열은 모두 비활성화한다.")
    @PutMapping
    public SettingsResponse setSettings(@Parameter(hidden = true) Principal principal, @Valid @RequestBody SettingsRequest request) {
        return new SettingsResponse(medicationService.setEnabledSlots(
                actorResolver.resolve(principal).userId(), request.enabledSlots()));
    }

    /**
     * 복약 설정 교체 요청.
     *
     * @param enabledSlots 활성으로 지정할 슬롯 전체; 빈 집합은 모두 해제, null 불가
     */
    public record SettingsRequest(
            @Schema(description = "활성 슬롯 전체. 빈 배열은 모두 비활성화", example = "[\"MORNING\",\"BEDTIME\"]")
            @NotNull Set<@NotNull MedicationSlot> enabledSlots
    ) {}
    /**
     * 복약 설정 조회·변경 응답.
     *
     * @param enabledSlots 표시 순서대로 정렬된 활성 슬롯 목록
     */
    public record SettingsResponse(
            @Schema(description = "변경 후 활성 슬롯 목록(표시 순서)", example = "[\"MORNING\",\"BEDTIME\"]")
            List<MedicationSlot> enabledSlots
    ) {}
}
