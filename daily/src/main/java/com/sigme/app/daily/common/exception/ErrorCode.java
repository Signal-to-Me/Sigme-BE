package com.sigme.app.daily.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 클라이언트에 반환할 HTTP 상태, 메시지, 식별 오류 코드를 정의한다.
 */
public enum ErrorCode {
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error", "CM-001"),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다", "CM-002"),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다", "CM-003"),
    DAILY_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "데일리 항목을 찾을 수 없습니다", "DC-001"),
    DATE_OUT_OF_RANGE(HttpStatus.BAD_REQUEST, "기록 가능한 날짜가 아닙니다", "DC-002"),
    CHECKLIST_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "체크리스트 항목을 찾을 수 없습니다", "DC-003");

    public final HttpStatus httpStatus;
    public final String message;
    public final String code;

    ErrorCode(HttpStatus httpStatus, String message, String code) {
        this.httpStatus = httpStatus;
        this.message = message;
        this.code = code;
    }
}
