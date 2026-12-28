package com.sigme.app.daily;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@EnabledIfEnvironmentVariable(named = "DAILY_TEST_POSTGRES_URL", matches = ".+")
@ActiveProfiles("postgres")
@SpringBootTest(properties = {
        "spring.datasource.url=${DAILY_TEST_POSTGRES_URL}",
        "spring.datasource.username=${DAILY_TEST_POSTGRES_USERNAME}",
        "spring.datasource.password=${DAILY_TEST_POSTGRES_PASSWORD}"
})
class DailyApplicationTests {

	@Test
	void contextLoads() {
	}

}
