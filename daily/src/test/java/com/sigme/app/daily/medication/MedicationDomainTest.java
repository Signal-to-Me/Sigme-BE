package com.sigme.app.daily.medication;

import com.sigme.app.daily.medication.domain.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class MedicationDomainTest {
    private final UUID userId = UUID.randomUUID();
    private final LocalDate date = LocalDate.of(2026, 12, 20);
    private final Instant tappedAt = Instant.parse("2026-12-21T12:00:00Z");

    @Nested
    @DisplayName("MedicationSetting.changeEnabledSlots")
    class ChangeEnabledSlots {
        @Test
        @DisplayName("활성 슬롯 전체를 교체하고 적용 기록일을 유지한다")
        void replacesSnapshot() {
            // given
            MedicationSetting setting = new MedicationSetting(userId, date, Set.of(MedicationSlot.NOON));

            // when
            setting.changeEnabledSlots(Set.of(MedicationSlot.MORNING, MedicationSlot.EVENING));

            // then
            assertThat(setting.getEnabledSlots()).containsExactlyInAnyOrder(MedicationSlot.MORNING, MedicationSlot.EVENING);
            assertThat(setting.getEffectiveDate()).isEqualTo(date);
        }

        @Test
        @DisplayName("빈 설정도 유효한 전체 비활성화 상태다")
        void acceptsEmptySnapshot() {
            // given
            MedicationSetting setting = new MedicationSetting(userId, date, Set.of(MedicationSlot.NOON));

            // when
            setting.changeEnabledSlots(Set.of());

            // then
            assertThat(setting.getEnabledSlots()).isEmpty();
        }
    }

    @Nested
    @DisplayName("MedicationRecord.check")
    class Check {
        @Test
        @DisplayName("체크하면 실제 탭 시각을 기록한다")
        void recordsTapTime() {
            // given
            MedicationRecord record = new MedicationRecord(userId, date, MedicationSlot.NOON);

            // when
            record.check(tappedAt);

            // then
            assertThat(record.isChecked()).isTrue();
            assertThat(record.getCheckedAt()).isEqualTo(tappedAt);
        }

        @Test
        @DisplayName("체크 시각이 없으면 기존 상태를 변경하지 않는다")
        void rejectsNullTapTime() {
            // given
            MedicationRecord record = new MedicationRecord(userId, date, MedicationSlot.NOON);
            record.check(tappedAt);

            // when & then
            assertThatNullPointerException().isThrownBy(() -> record.check(null));
            assertThat(record.isChecked()).isTrue();
            assertThat(record.getCheckedAt()).isEqualTo(tappedAt);
        }
    }

    @Nested
    @DisplayName("MedicationRecord.uncheck")
    class Uncheck {
        @Test
        @DisplayName("해제 시 체크 시각은 비우고 기록일과 슬롯은 유지한다")
        void preservesDateAndSlot() {
            // given
            MedicationRecord record = new MedicationRecord(userId, date, MedicationSlot.NOON);
            record.check(tappedAt);

            // when
            record.uncheck();

            // then
            assertThat(record.isChecked()).isFalse();
            assertThat(record.getCheckedAt()).isNull();
            assertThat(record.getRecordDate()).isEqualTo(date);
            assertThat(record.getSlot()).isEqualTo(MedicationSlot.NOON);
        }
    }
}