package com.sigme.app.daily.presentation;

import com.sigme.app.daily.application.DailyActor;
import com.sigme.app.daily.common.exception.DailyCheckException;
import com.sigme.app.daily.common.exception.ErrorCode;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * HTTP Principal을 DailyActor로 변환하는 인증 경계. local 프로필에서는 개발용 고정 회원만 허용한다.
 */
@Component
public class DailyActorResolver {
    private final Environment environment;

    DailyActorResolver(Environment environment) {
        this.environment = environment;
    }

    /**
     * 인증된 회원 컨텍스트를 얻는다. 실제 회원 인증 연동은 별도 작업이다.
     *
     * @param principal 인증 계층이 전달한 주체; 로컬 개발에서는 null 가능
     * @return 회원 UUID와 가입 기록일을 담은 DailyActor
     */
    public DailyActor resolve(Principal principal) {
        if (principal instanceof DailyActor actor) {
            return actor;
        }
        // 사용자 ID나 가입일을 HTTP 요청에서 신뢰하지 않는다.
        // local 프로필은 개발자 PC 루프백 전용 고정 개발 회원이다.
        if (principal == null && environment.acceptsProfiles(Profiles.of("local"))) {
            String id = environment.getRequiredProperty("daily.local-user-id");
            String joined = environment.getRequiredProperty("daily.local-joined-date");
            return new DailyActor(UUID.fromString(id), LocalDate.parse(joined));
        }
        throw new DailyCheckException(ErrorCode.UNAUTHENTICATED);
    }
}
