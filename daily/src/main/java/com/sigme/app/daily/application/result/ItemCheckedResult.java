package com.sigme.app.daily.application.result;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;

/**
 * 체크·해제 저장 후 클라이언트에 반환할 결과.
 *
 * @param recordDate 수정한 기록일
 * @param itemCode 수정한 복약 슬롯 또는 체크리스트 코드
 * @param checked 저장된 목표 체크 상태
 * @param checkedAt 체크 시각; 해제한 경우 null
 * @param hasRecord 해당 날짜의 복약·체크리스트 중 하나라도 체크되어 있으면 true
 */
public record ItemCheckedResult(
        @Schema(description = "수정한 데일리 기록일")
        LocalDate recordDate,
        @Schema(description = "수정한 복약 슬롯 또는 체크리스트 항목 코드")
        String itemCode,
        @Schema(description = "확정 체크 상태")
        boolean checked,
        @Schema(description = "저장된 체크 시각. 해제 시 null")
        Instant checkedAt,
        @Schema(description = "해당 날짜에 체크된 복약 또는 체크리스트 항목이 하나라도 있으면 true")
        boolean hasRecord
) {
}
