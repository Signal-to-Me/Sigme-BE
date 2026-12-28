package com.sigme.app.daily.infrastructure;

import com.sigme.app.daily.checklist.domain.*;
import com.sigme.app.daily.medication.domain.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.LocalDate;
import java.util.UUID;
import java.util.Set;
import static org.assertj.core.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "DAILY_TEST_POSTGRES_URL", matches = ".+")
@ActiveProfiles("postgres")
@SpringBootTest(properties = {
        "spring.datasource.url=${DAILY_TEST_POSTGRES_URL}",
        "spring.datasource.username=${DAILY_TEST_POSTGRES_USERNAME}",
        "spring.datasource.password=${DAILY_TEST_POSTGRES_PASSWORD}"
})
@Transactional
class DailySchemaTest {
    @Autowired ChecklistItemRepository items;
    @Autowired ChecklistRecordRepository checklist;
    @Autowired MedicationSettingRepository settings;
    @Autowired MedicationRecordRepository medication;
    @Autowired JdbcTemplate jdbc;

    @Test
    @DisplayName("공통 체크리스트 9개와 회원별 기록이 분리되어 있다")
    void separateTablesAndNineFixedChecklistItems() {
        assertThat(items.count()).isEqualTo(9);
        assertThat(items.findAll()).noneMatch(i -> i.getItemCode().equals("MORNING"));
        var user = UUID.randomUUID();
        assertThat(settings.findFirstByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(user, LocalDate.of(2026,12,20))).isEmpty();
        var date = LocalDate.of(2026,12,20);
        assertThat(checklist.findAllByUserIdAndRecordDate(user,date)).isEmpty();
        assertThat(medication.findAllByUserIdAndRecordDate(user,date)).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from medication_setting_history where user_id = ?", Long.class, user)).isZero();
    }

    @Test
    @DisplayName("복약 기록은 설정과 독립적으로 저장된다")
    void persistedMedicationRecordIsIndependentFromSettings() {
        var user = UUID.randomUUID();
        var date = LocalDate.of(2026,12,20);
        var setting = settings.saveAndFlush(new MedicationSetting(user, date, Set.of(MedicationSlot.NOON)));
        var record = medication.saveAndFlush(new MedicationRecord(user,date,MedicationSlot.NOON));
        assertThat(settings.findFirstByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(user, date)).isPresent();
        assertThat(medication.findByUserIdAndRecordDateAndSlot(user,date,MedicationSlot.NOON)).isPresent();
        assertThat(record.getId()).isNotNull();
        assertThat(setting.getId()).isNotNull();
        assertThat(medication.findAllByUserIdAndRecordDate(UUID.randomUUID(),date)).isEmpty();
    }
}
