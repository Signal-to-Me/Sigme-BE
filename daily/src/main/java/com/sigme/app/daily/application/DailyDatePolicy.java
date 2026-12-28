package com.sigme.app.daily.application;

import com.sigme.app.daily.common.exception.DailyCheckException;
import com.sigme.app.daily.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

import java.time.*;

/**
 * 한국 시간 오전 5시 기록일 경계와 회원의 일별·주간 선택 가능 범위를 계산한다.
 */
@Component
public class DailyDatePolicy {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private final Clock clock;

    /**
     * 시간 계산에 사용할 Clock을 주입받는다.
     *
     * @param clock 현재 시각을 읽는 의존성(테스트에서는 고정 가능)
     */
    public DailyDatePolicy(Clock clock) {
        this.clock = clock;
    }

    /**
     * 한국 시간 00:00~04:59는 전날, 05:00 이후는 당일을 기록일로 계산한다.
     *
     * @return 현재 데일리 기록일
     */
    public LocalDate today() {
        ZonedDateTime now = ZonedDateTime.now(clock.withZone(ZONE));
        LocalDate zonedDate = now.toLocalDate();
        return now.getHour() < 5
                ? zonedDate.minusDays(1)
                : zonedDate;
    }

    /**
     * 날짜가 속한 주의 월요일을 구한다.
     *
     * @param date 기준 날짜
     * @return 해당 주의 월요일
     */
    public LocalDate weekStart(LocalDate date) {
        return date.with(DayOfWeek.MONDAY);
    }

    /**
     * 가입일부터 기준 기록일까지의 날짜만 선택 가능하다고 판단한다.
     *
     * @param actor 인증된 회원 정보와 가입 기준 기록일
     * @param date 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @param today 요청 시작 시 한 번 계산한 기준 기록일
     * @return 가입일과 오늘을 포함한 범위 안이면 true
     */
    public boolean selectable(DailyActor actor, LocalDate date, LocalDate today) {
        // date는 사용자가 조회하거나 수정하려는 기록일이다.
        // actor.joinedDate()와 전달받은 today를 모두 포함하는 범위에서만 true를 반환한다.
        // 가입일 이전이면 false, today 이후이면 false. 가입일 당일과 today는 true다.
        // 이 함수 내부에서 today()를 다시 호출하지 않는다(한 요청에서 같은 기준일 사용).
        return !date.isBefore(actor.joinedDate()) && !date.isAfter(today);
    }

    /**
     * 이미 확정된 날짜가 조회·수정 가능한지 검사한다. 날짜 생략 처리는 하지 않는다.
     *
     * @param actor 인증된 회원 정보와 가입 기준 기록일
     * @param date 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @param today 요청 시작 시 한 번 계산한 기준 기록일
     * @throws DailyCheckException 날짜가 null이거나 선택 가능 범위를 벗어난 경우
     */
    public void requireSelectable(DailyActor actor, LocalDate date, LocalDate today) {
        // 날짜는 호출부에서 확정한다. 이 함수는 조회·수정 가능 여부만 검사한다.
        if (date == null) {
            throw new DailyCheckException(ErrorCode.INVALID_REQUEST);
        }
        if (!selectable(actor, date, today)) {
            throw new DailyCheckException(ErrorCode.DATE_OUT_OF_RANGE);
        }
    }

    /**
     * 확정된 주의 월요일이 가입 주부터 현재 주 범위에 속하는지 검사한다.
     *
     * @param actor 인증된 회원 정보와 가입 기준 기록일
     * @param weekStartDate 조회할 주의 월요일
     * @param today 요청 시작 시 한 번 계산한 기준 기록일
     * @throws DailyCheckException 주 시작일이 잘못되었거나 허용한 주 범위를 벗어난 경우
     */
    public void requireWeek(DailyActor actor, LocalDate weekStartDate, LocalDate today) {
        // 호출부에서 weekStart()로 구한 월요일을 받는다.
        if (weekStartDate == null || weekStartDate.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new DailyCheckException(ErrorCode.INVALID_REQUEST);
        }
        LocalDate firstWeek = weekStart(actor.joinedDate());
        LocalDate currentWeek = weekStart(today);
        // 가입 주와 현재 주 자체는 조회 가능하다. 각 날짜의 선택 가능 여부는 별도로 판단한다.
        if (weekStartDate.isBefore(firstWeek) || weekStartDate.isAfter(currentWeek)) {
            throw new DailyCheckException(ErrorCode.DATE_OUT_OF_RANGE);
        }
    }
}
