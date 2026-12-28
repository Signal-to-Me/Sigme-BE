package com.sigme.app.daily.infrastructure;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@EnabledIfEnvironmentVariable(named = "DAILY_TEST_POSTGRES_URL", matches = ".+")
@ActiveProfiles({"postgres", "local"})
@SpringBootTest(properties = {
        "spring.datasource.url=${DAILY_TEST_POSTGRES_URL}",
        "spring.datasource.username=${DAILY_TEST_POSTGRES_USERNAME}",
        "spring.datasource.password=${DAILY_TEST_POSTGRES_PASSWORD}",
        "daily.local-user-id=00000000-0000-0000-0000-000000000999",
        "daily.local-joined-date=2026-12-01"
})
class DailyLocalApiTest {
    @Autowired
    private WebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Nested
    @DisplayName("로컬 프로필")
    class LocalProfile {
        @Test
        @DisplayName("인증 정보 없이 개발용 회원의 일별 상태를 조회한다")
        void allowsLocalDevelopmentActor() throws Exception {
            // when & then
            mvc.perform(get("/api/daily").param("date", "2026-12-20"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.recordDate").value("2026-12-20"))
                    .andExpect(jsonPath("$.checklistItems.length()").value(9));
        }

        @Test
        @DisplayName("Swagger 명세에 Daily API 5개가 모두 포함된다")
        void exposesOpenApiContract() throws Exception {
            // when & then
            mvc.perform(get("/v3/api-docs"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.paths['/api/daily'].get").exists())
                    .andExpect(jsonPath("$.paths['/api/daily/week'].get").exists())
                    .andExpect(jsonPath("$.paths['/api/daily/{recordDate}/items/{itemCode}'].put").exists())
                    .andExpect(jsonPath("$.paths['/api/daily/medication/settings'].get").exists())
                    .andExpect(jsonPath("$.paths['/api/daily/medication/settings'].put").exists());
        }
    }
}