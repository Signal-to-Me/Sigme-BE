package com.sigme.app.daily.infrastructure;

import com.sigme.app.daily.application.*;
import jakarta.persistence.EntityManager;
import com.sigme.app.daily.checklist.domain.*;
import com.sigme.app.daily.common.exception.ErrorCode;
import com.sigme.app.daily.common.exception.SigmeException;
import com.sigme.app.daily.medication.application.MedicationService;
import com.sigme.app.daily.medication.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.*;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@EnabledIfEnvironmentVariable(named = "DAILY_TEST_POSTGRES_URL", matches = ".+")
@ActiveProfiles("postgres")
@Import(DailyPostgreSQLTest.FixedClockConfig.class)
@SpringBootTest(properties = {
        "spring.datasource.url=${DAILY_TEST_POSTGRES_URL}",
        "spring.datasource.username=${DAILY_TEST_POSTGRES_USERNAME}",
        "spring.datasource.password=${DAILY_TEST_POSTGRES_PASSWORD}"
})
@Transactional
class DailyPostgreSQLTest {
    private static final LocalDate DATE = LocalDate.of(2026,12,20);
    private static final Instant TAP = Instant.parse("2026-12-21T12:00:00Z");
    private final UUID user = UUID.randomUUID();

    @TestConfiguration
    static class FixedClockConfig {
        @Bean @Primary Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-12-27T01:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired DailyCheckService daily;
    @Autowired MedicationService medication;
    @Autowired MedicationRecordRepository medRecords;
    @Autowired MedicationSettingRepository settings;
    @Autowired EntityManager entityManager;
    @Autowired ChecklistRecordRepository checklistRecords;
    @Autowired JdbcTemplate jdbc;
    @Autowired WebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach void setup() { mvc = MockMvcBuilders.webAppContextSetup(context).build(); }
    private DailyActor actor(UUID id) { return new DailyActor(id, LocalDate.of(2026,12,1)); }

    @Nested
    @DisplayName("DB 스키마")
    class Schema {
        @Test
        @DisplayName("복약·체크리스트 4개 테이블이 존재한다")
        void schemaHasFourDomainTables() {
            assertThat(jdbc.queryForList("""
                    select table_name from information_schema.tables
                    where table_schema=current_schema() and table_type='BASE TABLE'
                    """,String.class)).containsExactlyInAnyOrder("checklist_item","checklist_record",
                    "medication_setting_history","medication_record","flyway_schema_history");
        }

    }

    @Nested
    @DisplayName("복약 설정 스냅샷")
    class MedicationSettings {
        @Test
        @DisplayName("JSONB 설정의 이전 날짜를 보존하고 같은 날짜는 수정한다")
        void medicationSnapshotJsonbPreservesHistoryAndSameDayChange() {
            var yesterday = LocalDate.of(2026, 12, 26);
            var today = LocalDate.of(2026, 12, 27);
            settings.saveAndFlush(new MedicationSetting(user, yesterday, Set.of(MedicationSlot.NOON)));
            entityManager.clear();

            assertThat(medication.getEnabledSlots(user)).containsExactly(MedicationSlot.NOON);
            assertThat(medication.setEnabledSlots(user, Set.of(MedicationSlot.MORNING, MedicationSlot.EVENING)))
                    .containsExactly(MedicationSlot.MORNING, MedicationSlot.EVENING);
            entityManager.flush();
            entityManager.clear();
            assertThat(settings.findFirstByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(user, yesterday)
                    .orElseThrow().getEnabledSlots()).containsExactly(MedicationSlot.NOON);
            assertThat(settings.findFirstByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(user, today)
                    .orElseThrow().getEnabledSlots()).containsExactlyInAnyOrder(MedicationSlot.MORNING, MedicationSlot.EVENING);

            assertThat(medication.setEnabledSlots(user, Set.of())).isEmpty();
            entityManager.flush();
            entityManager.clear();
            assertThat(medication.getEnabledSlots(user)).isEmpty();
            assertThat(settings.findFirstByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(user, yesterday)
                    .orElseThrow().getEnabledSlots()).containsExactly(MedicationSlot.NOON);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM medication_setting_history WHERE user_id = ?", Long.class, user))
                    .isEqualTo(2L);
        }

        @Test
        @DisplayName("회원별 설정 변경이 독립적이며 선택한 슬롯만 노출된다")
        void settingsArePerUserAndSelectedSlotsOnly() {
            medication.setEnabledSlots(user,Set.of(MedicationSlot.EVENING,MedicationSlot.MORNING));
            assertThat(medication.getEnabledSlots(user)).containsExactly(MedicationSlot.MORNING,MedicationSlot.EVENING);
            assertThat(medication.getEnabledSlots(UUID.randomUUID())).isEmpty();
            assertThat(daily.getDaily(actor(user),null).medicationChips()).hasSize(2);
            medication.setEnabledSlots(user,Set.of());
            assertThat(daily.getDaily(actor(user),null).medicationChips()).isEmpty();
        }

    }

    @Nested
    @DisplayName("복약 조회")
    class MedicationStates {
        @Test
        @DisplayName("선택 날짜 활성 설정과 기존 기록을 합친다")
        void medicationStatesUseSelectedDateSnapshotAndRetainDisabledRecords() {
            var first = LocalDate.of(2026, 12, 24);
            var second = first.plusDays(2);
            settings.saveAndFlush(new MedicationSetting(user, first, Set.of(MedicationSlot.MORNING, MedicationSlot.NOON)));
            settings.saveAndFlush(new MedicationSetting(user, second, Set.of(MedicationSlot.EVENING)));

            var noon = new MedicationRecord(user, second, MedicationSlot.NOON);
            noon.check(TAP);
            medRecords.saveAndFlush(noon);
            medRecords.saveAndFlush(new MedicationRecord(user, second, MedicationSlot.BEDTIME));
            entityManager.clear();

            assertThat(medication.getMedicationStates(user, first.plusDays(1)))
                    .extracting(state -> state.slotCode())
                    .containsExactly(MedicationSlot.MORNING, MedicationSlot.NOON);
            var states = medication.getMedicationStates(user, second);
            assertThat(states).extracting(state -> state.slotCode())
                    .containsExactly(MedicationSlot.NOON, MedicationSlot.EVENING, MedicationSlot.BEDTIME);
            assertThat(states.get(0).checked()).isTrue();
            assertThat(states.get(0).checkedAt()).isEqualTo(TAP);
            assertThat(states.subList(1, 3)).allSatisfy(state -> {
                assertThat(state.checked()).isFalse();
                assertThat(state.checkedAt()).isNull();
            });
            assertThat(medRecords.findAllByUserIdAndRecordDate(user, second)).hasSize(2);
            assertThat(medRecords.findAllByUserIdAndRecordDate(user, first.plusDays(1))).isEmpty();
            assertThat(medication.getMedicationStates(UUID.randomUUID(), second)).isEmpty();
        }

        @Test
        @DisplayName("빈 스냅샷 이전의 활성 슬롯으로 돌아가지 않는다")
        void emptySnapshotDoesNotFallBackToOlderEnabledSlots() {
            var first = LocalDate.of(2026, 12, 24);
            settings.saveAndFlush(new MedicationSetting(user, first, Set.of(MedicationSlot.NOON)));
            settings.saveAndFlush(new MedicationSetting(user, first.plusDays(2), Set.of()));
            entityManager.clear();
            assertThat(medication.getMedicationStates(user, first.minusDays(1))).isEmpty();
            assertThat(medication.getMedicationStates(user, first.plusDays(1)))
                    .extracting(state -> state.slotCode()).containsExactly(MedicationSlot.NOON);
            assertThat(medication.getMedicationStates(user, first.plusDays(3))).isEmpty();
            assertThat(medRecords.findAllByUserIdAndRecordDate(user, first.plusDays(3))).isEmpty();
        }

    }

    @Nested
    @DisplayName("복약 체크 저장")
    class MedicationCheck {
        @Test
        @DisplayName("첫 체크만 저장하며 해제 후 기존 행을 유지한다")
        void medicationCheckInsertsOnlyOnceAndPreservesRecordAfterUncheck() {
            var date = LocalDate.of(2026, 12, 26);
            settings.saveAndFlush(new MedicationSetting(user, date, Set.of(MedicationSlot.NOON)));
            medication.setChecked(user, date, MedicationSlot.NOON, false, null);
            assertThat(medRecords.findAllByUserIdAndRecordDate(user, date)).isEmpty();

            medication.setChecked(user, date, MedicationSlot.NOON, true, TAP);
            entityManager.flush();
            entityManager.clear();
            var first = medRecords.findByUserIdAndRecordDateAndSlot(user, date, MedicationSlot.NOON).orElseThrow();
            assertThat(first.getCheckedAt()).isEqualTo(TAP);
            assertThat(medication.hasCheckedRecord(user, date)).isTrue();

            medication.setChecked(user, date, MedicationSlot.NOON, true, TAP);
            entityManager.flush();
            entityManager.clear();
            assertThat(medRecords.findAllByUserIdAndRecordDate(user, date)).hasSize(1);

            medication.setChecked(user, date, MedicationSlot.NOON, false, null);
            entityManager.flush();
            entityManager.clear();
            var unchecked = medRecords.findByUserIdAndRecordDateAndSlot(user, date, MedicationSlot.NOON).orElseThrow();
            assertThat(unchecked.getId()).isEqualTo(first.getId());
            assertThat(unchecked.isChecked()).isFalse();
            assertThat(unchecked.getCheckedAt()).isNull();
            assertThat(medication.hasCheckedRecord(user, date)).isFalse();

            medication.setChecked(user, date, MedicationSlot.NOON, true, TAP.plusSeconds(15));
            entityManager.flush();
            entityManager.clear();
            assertThat(medRecords.findByUserIdAndRecordDateAndSlot(user, date, MedicationSlot.NOON).orElseThrow()
                    .getCheckedAt()).isEqualTo(TAP.plusSeconds(15));
        }

        @Test
        @DisplayName("선택 날짜 설정과 기존 기록을 기준으로 체크 허용 여부를 판단한다")
        void medicationCheckRespectsSelectedDateAndAllowsRetainedRecords() {
            var earlier = LocalDate.of(2026, 12, 25);
            var later = earlier.plusDays(1);
            settings.saveAndFlush(new MedicationSetting(user, earlier, Set.of(MedicationSlot.NOON)));
            settings.saveAndFlush(new MedicationSetting(user, later, Set.of()));
            medication.setChecked(user, earlier, MedicationSlot.NOON, true, TAP);

            assertThatThrownBy(() -> medication.setChecked(user, later, MedicationSlot.NOON, true, TAP))
                    .isInstanceOfSatisfying(SigmeException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.DAILY_ITEM_NOT_FOUND));
            assertThatThrownBy(() -> medication.setChecked(user, earlier, MedicationSlot.NOON, true, null))
                    .isInstanceOfSatisfying(SigmeException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));

            // 설정 변경 전에 만들어진 기존 기록은 해당 날짜 스냅샷에 없어도 수정할 수 있다.
            var retained = new MedicationRecord(user, later, MedicationSlot.NOON);
            retained.check(TAP);
            medRecords.saveAndFlush(retained);
            medication.setChecked(user, later, MedicationSlot.NOON, false, null);
            entityManager.flush();
            entityManager.clear();
            assertThat(medRecords.findByUserIdAndRecordDateAndSlot(user, later, MedicationSlot.NOON).orElseThrow()
                    .isChecked()).isFalse();
            assertThat(medRecords.findByUserIdAndRecordDateAndSlot(user, earlier, MedicationSlot.NOON).orElseThrow()
                    .isChecked()).isTrue();
        }

        @Test
        @DisplayName("설정 해제 후에도 과거 체크 기록은 남아 있다")
        void stoppingMedicationDoesNotErasePastRecord() {
            settings.saveAndFlush(new MedicationSetting(user, DATE, Set.of(MedicationSlot.NOON)));
            daily.setChecked(actor(user),DATE,"NOON",true,TAP);
            var id = medRecords.findByUserIdAndRecordDateAndSlot(user,DATE,MedicationSlot.NOON).orElseThrow().getId();
            medication.setEnabledSlots(user,Set.of());
            assertThat(daily.getDaily(actor(user),null).medicationChips()).isEmpty();
            assertThat(daily.getDaily(actor(user),DATE).medicationChips()).singleElement()
                    .satisfies(i -> { assertThat(i.slotCode()).isEqualTo(MedicationSlot.NOON); assertThat(i.checked()).isTrue(); });
            assertThat(medRecords.findById(id)).isPresent();
            assertThat(daily.setChecked(actor(user),DATE,"NOON",false,null).hasRecord()).isFalse();
            assertThat(medRecords.findById(id).orElseThrow().getCheckedAt()).isNull();
        }

    }

    @Nested
    @DisplayName("일별 조회")
    class DailyRead {
        @Test
        @DisplayName("신규 회원은 복약 없음과 체크리스트 9개를 조회한다")
        void newUserHasNoMedicationAndNineChecklistItems() {
            var result = daily.getDaily(actor(user),DATE);
            assertThat(result.medicationChips()).isEmpty();
            assertThat(result.checklistItems()).hasSize(9).allSatisfy(i -> {
                assertThat(i.checked()).isFalse();
                assertThat(i.checkedAt()).isNull();
            });
            assertThat(medRecords.findAllByUserIdAndRecordDate(user,DATE)).isEmpty();
            assertThat(checklistRecords.findAllByUserIdAndRecordDate(user,DATE)).isEmpty();
        }

    }

    @Nested
    @DisplayName("주간 조회")
    class DailyWeek {
        @Test
        @DisplayName("복약이나 체크리스트가 하나라도 체크되어 있으면 점을 표시한다")
        void medicationAndChecklistBothContributeToWeekDot() {
            settings.saveAndFlush(new MedicationSetting(user, DATE, Set.of(MedicationSlot.MORNING)));
            daily.setChecked(actor(user),DATE,"MORNING",true,TAP);
            daily.setChecked(actor(user),DATE,"SLEEP_6H",true,TAP);
            assertThat(daily.getWeek(actor(user),DATE).days().getLast().hasRecord()).isTrue();
            assertThat(daily.setChecked(actor(user),DATE,"MORNING",false,null).hasRecord()).isTrue();
            assertThat(daily.setChecked(actor(user),DATE,"SLEEP_6H",false,null).hasRecord()).isFalse();
            assertThat(daily.getWeek(actor(user),DATE).days().getLast().hasRecord()).isFalse();
            assertThat(medRecords.findAllByUserIdAndRecordDate(user,DATE)).hasSize(1);
            assertThat(checklistRecords.findAllByUserIdAndRecordDate(user,DATE)).hasSize(1);
        }

        @Test
        @DisplayName("월요일~일요일 7일과 날짜 선택 가능 여부를 반환한다")
        void weekReturnsMondayThroughSundayAndMarksOnlySelectableDates() {
            var joined = LocalDate.of(2026, 12, 23);
            var member = new DailyActor(user, joined);
            var week = daily.getWeek(member, null);
            assertThat(week.weekStartDate()).isEqualTo(LocalDate.of(2026, 12, 21));
            assertThat(week.weekEndDate()).isEqualTo(LocalDate.of(2026, 12, 27));
            assertThat(week.days()).hasSize(7);
            assertThat(week.days().subList(0, 2)).allSatisfy(day -> assertThat(day.selectable()).isFalse());
            assertThat(week.days().subList(2, 7)).allSatisfy(day -> assertThat(day.selectable()).isTrue());
            assertThat(week.days()).allSatisfy(day -> assertThat(day.hasRecord()).isFalse());
            assertThat(week.days().getLast().today()).isTrue();
            assertThat(week.canGoPreviousWeek()).isFalse();
            assertThat(week.canGoNextWeek()).isFalse();
        }

    }

    @Nested
    @DisplayName("HTTP 요청과 응답")
    class HttpContract {
        @Test
        @DisplayName("체크 시각 누락과 잘못된 항목을 거절한다")
        void missingCheckTimestampAndUnknownItemReturnClientErrors() throws Exception {
            mvc.perform(put("/api/daily/2026-12-27/items/SLEEP_6H").principal(actor(user))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"checked\":true}"))
                    .andExpect(status().isBadRequest());
            mvc.perform(put("/api/daily/2026-12-27/items/UNKNOWN").principal(actor(user))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"checked\":true,\"tappedAt\":\"2026-12-27T01:00:00Z\"}"))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("비활성 슬롯과 선택 불가능 날짜는 거절한다")
        void disabledSlotCannotCreateNewRecordAndDatesAreValidated() throws Exception {
            mvc.perform(put("/api/daily/2026-12-27/items/NOON").principal(actor(user))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"checked\":true,\"tappedAt\":\"2026-12-27T01:00:00Z\"}"))
                    .andExpect(status().is4xxClientError());
            mvc.perform(get("/api/daily").principal(actor(user)).param("date","2026-12-28"))
                    .andExpect(status().isBadRequest());
            mvc.perform(get("/api/daily").principal(actor(user)).param("date","2026-11-30"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("인증 정보가 필요하고 빈 복약 설정을 허용한다")
        void settingsHttpContractRequiresIdentityAndAllowsEmptySelection() throws Exception {
            mvc.perform(get("/api/daily/medication/settings")).andExpect(status().isUnauthorized());
            mvc.perform(put("/api/daily/medication/settings").principal(actor(user))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"enabledSlots\":[\"MORNING\",\"BEDTIME\"]}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.enabledSlots.length()").value(2));
            mvc.perform(get("/api/daily").principal(actor(user))).andExpect(status().isOk())
                    .andExpect(jsonPath("$.medicationChips.length()").value(2))
                    .andExpect(jsonPath("$.checklistItems.length()").value(9));
            mvc.perform(put("/api/daily/medication/settings").principal(actor(user))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"enabledSlots\":[]}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.enabledSlots.length()").value(0));
            mvc.perform(put("/api/daily/medication/settings").principal(actor(user))
                    .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        }

    }

}
