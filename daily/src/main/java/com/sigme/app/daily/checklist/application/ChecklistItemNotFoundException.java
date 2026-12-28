package com.sigme.app.daily.checklist.application;

import com.sigme.app.daily.common.exception.ErrorCode;
import com.sigme.app.daily.common.exception.SigmeException;

import java.util.HashMap;
import java.util.Map;

/**
 * 존재하지 않는 체크리스트 항목을 요청했을 때 반환하는 예외.
 */
public class ChecklistItemNotFoundException extends SigmeException {
    public ChecklistItemNotFoundException(String itemCode) {
        super(ErrorCode.CHECKLIST_ITEM_NOT_FOUND, new HashMap<>(Map.of("itemCode", itemCode)));
    }
}
