package com.sigme.app.daily.application;

import com.sigme.app.daily.common.exception.DailyCheckException;
import com.sigme.app.daily.common.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class DailyDatePolicyTest {

    private final LocalDate joined = LocalDate.of(2026, 12, 23);
    private final LocalDate today = LocalDate.of(2026, 12, 27);
    private final DailyActor actor = new DailyActor(UUID.randomUUID(), joined);
    private final DailyDatePolicy policy = at("2026-12-27T01:00:00Z");

    @Nested
    @DisplayName("today")
    class Today {
        @Test
        @DisplayName("한국 시간 04:59:59이면 어제 기록일을 반환한다")
        void beforeBoundary() {
            assertThat(at("2026-12-26T19:59:59Z").today()).isEqualTo(LocalDate.of(2026, 12, 26));
        }

        @Test
        @DisplayName("한국 시간 05:00이면 오늘 기록일을 반환한다")
        void atBoundary() {
            assertThat(at("2026-12-26T20:00:00Z").today()).isEqualTo(today);
        }
    }

    @Nested
    @DisplayName("requireSelectable")
    class RequireSelectable {
        @Test
        @DisplayName("가입일과 오늘을 포함하여 선택할 수 있다")
        void includesBothBoundaries() {
            assertThatCode(() -> policy.requireSelectable(actor, joined, today)).doesNotThrowAnyException();
            assertThatCode(() -> policy.requireSelectable(actor, today, today)).doesNotThrowAnyException();
        }

        @Nested
        @DisplayName("실패 - 날짜 범위")
        class DateRangeFailure {
            @Test
            @DisplayName("가입일 이전 날짜는 선택할 수 없다")
            void beforeJoin() {
                assertThatThrownBy(() -> policy.requireSelectable(actor, joined.minusDays(1), today))
                        .isInstanceOfSatisfying(DailyCheckException.class,
                                e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.DATE_OUT_OF_RANGE));
            }

            @Test
            @DisplayName("현재 기록일 이후의 날짜는 선택할 수 없다")
            void futureDate() {
                assertThatThrownBy(() -> policy.requireSelectable(actor, today.plusDays(1), today))
                        .isInstanceOfSatisfying(DailyCheckException.class,
                                e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.DATE_OUT_OF_RANGE));
            }

            @Test
            @DisplayName("확정된 날짜가 null이면 오늘로 바꾸지 않고 거절한다")
            void nullDate() {
                assertThatThrownBy(() -> policy.requireSelectable(actor, null, today))
                        .isInstanceOfSatisfying(DailyCheckException.class,
                                e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
            }
        }
    }

    @Nested
    @DisplayName("requireWeek")
    class RequireWeek {
        @Test
        @DisplayName("가입 주의 월요일부터 주 자체를 조회할 수 있다")
        void includesSignupWeek() {
            LocalDate monday = policy.weekStart(joined);
            assertThat(monday).isEqualTo(LocalDate.of(2026, 12, 21));
            assertThatCode(() -> policy.requireWeek(actor, monday, today)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("가입 주 이전과 현재 주 이후는 조회할 수 없다")
        void rejectsOutsideWeekRange() {
            assertThatThrownBy(() -> policy.requireWeek(actor, LocalDate.of(2026, 12, 14), today))
                    .isInstanceOf(DailyCheckException.class);
            assertThatThrownBy(() -> policy.requireWeek(actor, LocalDate.of(2026, 12, 28), today))
                    .isInstanceOf(DailyCheckException.class);
        }

        @Test
        @DisplayName("월요일을 시작으로 월과 연도 경계를 계산한다")
        void weekAcrossNewYear() {
            assertThat(policy.weekStart(LocalDate.of(2027, 1, 1))).isEqualTo(LocalDate.of(2026, 12, 28));
        }
    }

    private DailyDatePolicy at(String instant) {
        return new DailyDatePolicy(Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
    }
}