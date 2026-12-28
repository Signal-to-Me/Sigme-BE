package com.sigme.app.daily.presentation;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * 체크·해제 HTTP 요청 본문.
 *
 * @param checked 목표 체크 상태; null 불가
 * @param tappedAt 체크인 경우 필수 실제 탭 시각; 해제 시 생략 가능
 */
public record CheckRequest(
        @Schema(description = "목표 체크 상태. true 체크, false 해제")
        @NotNull Boolean checked,
        @Schema(description = "실제 체크 시각. 체크 요청이면 필수, 해제 시 생략 가능")
        Instant tappedAt
) {
}
