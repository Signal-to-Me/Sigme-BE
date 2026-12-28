package com.sigme.app.daily.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;

/**
 * 도메인 예외와 요청 변환·검증 오류를 공통 ErrorResponse로 변환한다.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    /**
     * 서비스가 발생시킨 예외를 해당 오류 코드의 HTTP 상태로 반환한다.
     *
     * @param e 서비스 예외
     * @return 오류 상태와 응답 본문
     */
    @ExceptionHandler(SigmeException.class)
    public ResponseEntity<ErrorResponse> handleDomain(SigmeException e) {
        var error = e.getErrorCode();
        return ResponseEntity.status(error.httpStatus).body(new ErrorResponse(error.httpStatus,
                e.getClass().getSimpleName(), e.getOccurredAt(), error.code, e.getMessage(), e.getDetails()));
    }

    /**
     * HTTP 요청 변환 또는 Bean Validation 실패를 400으로 반환한다.
     *
     * @param e 요청 처리 예외
     * @return 400 오류 응답
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception e) {
        return response(ErrorCode.INVALID_REQUEST, e);
    }

    /**
     * 미처리 예외를 기록하고 500 오류 응답으로 반환한다.
     *
     * @param e 처리되지 않은 예외
     * @return 500 오류 응답
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception e) {
        log.error("Daily 요청 처리 실패", e);
        return response(ErrorCode.INTERNAL_SERVER_ERROR, e);
    }

    private ResponseEntity<ErrorResponse> response(ErrorCode error, Exception e) {
        return ResponseEntity.status(error.httpStatus).body(new ErrorResponse(error.httpStatus,
                e.getClass().getSimpleName(), Instant.now(), error.code, error.message, null));
    }
}
