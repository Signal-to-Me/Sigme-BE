package com.sigme.app.daily.common.exception;

import com.sigme.app.daily.common.exception.ErrorCode;
import com.sigme.app.daily.common.exception.SigmeException;

import java.util.HashMap;

/**
 * Daily 공통 요청·날짜 정책 오류를 전달하는 예외.
 */
public class DailyCheckException extends SigmeException {
    public DailyCheckException(ErrorCode errorcode, HashMap<String, Object> details) {
        super(errorcode, details);
    }

    public DailyCheckException(ErrorCode errorCode) {
        super(errorCode);
    }

    public DailyCheckException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
