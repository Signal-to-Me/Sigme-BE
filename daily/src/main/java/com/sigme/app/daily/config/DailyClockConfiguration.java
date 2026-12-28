package com.sigme.app.daily.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Clock;

/**
 * 시간 의존 코드에 동일한 Clock을 주입하기 위한 설정.
 */
@Configuration
class DailyClockConfiguration {
    /**
     * 시스템 UTC 시각을 사용하는 Clock Bean을 제공한다.
     *
     * @return 현재 시각을 읽는 Clock
     */
    @Bean
    Clock dailyClock() {
        return Clock.systemUTC();
    }
}
