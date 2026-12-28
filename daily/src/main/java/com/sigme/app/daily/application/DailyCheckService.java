package com.sigme.app.daily.application;

import com.sigme.app.daily.application.result.DailyDateResult;
import com.sigme.app.daily.application.result.DailyWeekResult;
import com.sigme.app.daily.application.result.ItemCheckedResult;

import java.time.Instant;
import java.time.LocalDate;

/**
 * 일별 조회, 주간 조회, 체크·해제 저장을 제공하는 데일리 애플리케이션 계약.
 */
public interface DailyCheckService {
    /**
     * 선택 날짜의 복약 칩과 고정 체크리스트를 조회한다.
     *
     * @param actor 인증된 회원 정보와 가입 기준 기록일
     * @param requestedDate 조회 날짜; 생략(null)하면 오늘
     * @return 기록일, 기준일, 최초 선택 가능일, 복약·체크리스트 상태
     */
    DailyDateResult getDaily(DailyActor actor, LocalDate requestedDate);
    /**
     * 선택한 주(월~일)의 기록 여부와 선택 가능 여부를 조회한다.
     *
     * @param actor 인증된 회원 정보와 가입 기준 기록일
     * @param requestedDate 조회할 주에 포함된 날짜; 생략(null)하면 현재 주
     * @return 주간 시작·종료일, 이동 가능 여부, 7일의 상태
     */
    DailyWeekResult getWeek(DailyActor actor, LocalDate requestedDate);
    /**
     * 항목 코드에 맞는 도메인에 목표 체크 상태를 저장한다.
     *
     * @param actor 인증된 회원 정보와 가입 기준 기록일
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @param itemCode 복약 슬롯 또는 체크리스트 항목 코드
     * @param checked 목표 체크 상태(true: 체크, false: 해제)
     * @param tappedAt 사용자가 실제로 체크한 시각; 해제할 때는 null 가능
     * @return 확정 체크 상태와 해당 날짜에 체크 기록이 남아 있는지 여부
     */
    ItemCheckedResult setChecked(DailyActor actor, LocalDate recordDate, String itemCode,
                                 boolean checked, Instant tappedAt);
}
