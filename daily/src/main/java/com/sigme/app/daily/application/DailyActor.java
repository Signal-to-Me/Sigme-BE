package com.sigme.app.daily.application;

import java.security.Principal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

// 인증 계층에서 전달하는 회원 식별자와 가입 기준 기록일.
/**
 * Daily 기능에 필요한 인증된 회원 컨텍스트.
 *
 * @param userId 회원의 고유 UUID
 * @param joinedDate 가장 이른 선택 가능 기록일(가입 기준)
 */
public record DailyActor(
        UUID userId,
        LocalDate joinedDate
) implements Principal {
    public DailyActor {
        Objects.requireNonNull(userId);
        Objects.requireNonNull(joinedDate);
    }

    /**
     * Principal이 요구하는 인증 주체 식별 문자열을 반환한다.
     *
     * @return 회원 UUID 문자열
     */
    @Override
    public String getName() {
        return userId.toString();
    }
}
