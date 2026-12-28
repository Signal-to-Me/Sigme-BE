package com.sigme.app.daily.common.exception;

import lombok.Getter;

import java.time.Instant;
import java.util.HashMap;

/**
 * 서비스 오류의 공통 예외. errorCode는 오류 분류, details는 추가 정보, occurredAt은 예외 발생 시각이다.
 */
@Getter
public class SigmeException extends RuntimeException{
    private final ErrorCode errorCode;
    private final HashMap<String, Object> details = new HashMap<>();
    private final Instant occurredAt;

    public SigmeException(ErrorCode errorcode, HashMap<String, Object> details) {
        super(errorcode.message);
        this.errorCode = errorcode;
        this.occurredAt = Instant.now();
        this.details.putAll(details);
    }

    public SigmeException(ErrorCode errorCode) {
        super(errorCode.message);
        this.errorCode = errorCode;
        this.occurredAt = Instant.now();
    }

    public SigmeException(ErrorCode errorCode, String message) {
        super(message == null || message.isBlank() ? errorCode.message : message);
        this.errorCode = errorCode;
        this.occurredAt = Instant.now();
    }
}
