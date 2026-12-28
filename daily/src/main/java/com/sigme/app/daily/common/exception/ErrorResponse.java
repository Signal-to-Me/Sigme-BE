package com.sigme.app.daily.common.exception;

import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Map;

/**
 * 오류 발생 시 반환하는 공통 HTTP 응답 본문.
 *
 * @param status HTTP 상태
 * @param exceptionName 예외의 클래스 이름
 * @param occurredAt 예외 발생 시각
 * @param errorCode 서비스의 식별 오류 코드
 * @param message 사용자에게 전달할 오류 설명
 * @param details 오류와 관련된 추가 정보; 없으면 null 또는 빈 Map
 */
public record ErrorResponse(
        HttpStatus status,
        String exceptionName,
        Instant occurredAt,
        String errorCode,
        String message,
        Map<String, Object> details
) {
}
