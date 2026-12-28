package com.sigme.app.daily.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** 로컬 개발 전용 API 명세 설정. 운영 환경에서는 Swagger 문서를 노출하지 않는다. */
@Configuration
@Profile("local")
public class LocalOpenApiConfiguration {
    @Bean
    OpenAPI dailyOpenApi() {
        return new OpenAPI().info(new Info()
                .title("SigMe Daily API")
                .version("1.0")
                .description("로컬 개발 전용. 인증 연동 전에는 고정 개발 회원으로 호출한다."));
    }
}