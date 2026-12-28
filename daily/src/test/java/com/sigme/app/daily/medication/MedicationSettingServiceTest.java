package com.sigme.app.daily.medication;

import com.sigme.app.daily.application.DailyDatePolicy;
import com.sigme.app.daily.medication.application.MedicationService;
import com.sigme.app.daily.medication.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MedicationSettingServiceTest {

    @Mock
    private MedicationSettingRepository settings;
    @Mock
    private MedicationRecordRepository records;

    private MedicationService service;
    private final UUID userId = UUID.randomUUID();
    private final LocalDate today = LocalDate.of(2026, 12, 28);

    @BeforeEach
    void setUp() {
        DailyDatePolicy datePolicy = new DailyDatePolicy(
                Clock.fixed(Instant.parse("2026-12-28T10:00:00Z"), ZoneOffset.UTC)
        );
        service = new MedicationService(settings, records, datePolicy);
    }

    @Nested
    @DisplayName("getEnabledSlots")
    class GetEnabledSlots {
        @Test
        @DisplayName("설정이 없으면 빈 목록을 반환한다")
        void returnsEmptyWhenNoSetting() {
            // given
            givenLatest(Optional.empty());

            // when
            List<MedicationSlot> result = service.getEnabledSlots(userId);

            // then
            assertThat(result).isEmpty();
            verify(settings, never()).save(any());
            verifyNoInteractions(records);
        }

        @Test
        @DisplayName("활성 슬롯을 표시 순서대로 반환한다")
        void returnsDisplayOrder() {
            // given
            givenLatest(Optional.of(snapshot(today, Set.of(MedicationSlot.EVENING, MedicationSlot.MORNING))));

            // when
            List<MedicationSlot> result = service.getEnabledSlots(userId);

            // then
            assertThat(result).containsExactly(MedicationSlot.MORNING, MedicationSlot.EVENING);
        }
    }

    @Nested
    @DisplayName("setEnabledSlots")
    class SetEnabledSlots {
        @Test
        @DisplayName("첫 활성 설정은 오늘의 전체 스냅샷을 저장한다")
        void createsFirstSnapshot() {
            // given
            givenLatest(Optional.empty());

            // when
            List<MedicationSlot> result = service.setEnabledSlots(userId, Set.of(MedicationSlot.EVENING, MedicationSlot.MORNING));

            // then
            ArgumentCaptor<MedicationSetting> captor = ArgumentCaptor.forClass(MedicationSetting.class);
            verify(settings).save(captor.capture());
            MedicationSetting saved = captor.getValue();
            assertThat(saved.getUserId()).isEqualTo(userId);
            assertThat(saved.getEffectiveDate()).isEqualTo(today);
            assertThat(saved.getEnabledSlots()).containsExactlyInAnyOrder(MedicationSlot.MORNING, MedicationSlot.EVENING);
            assertThat(result).containsExactly(MedicationSlot.MORNING, MedicationSlot.EVENING);
        }

        @Test
        @DisplayName("같은 날짜의 변경은 기존 스냅샷을 갱신하고 새 행을 저장하지 않는다")
        void updatesSameDay() {
            // given
            MedicationSetting setting = snapshot(today, Set.of(MedicationSlot.NOON));
            givenLatest(Optional.of(setting));

            // when
            List<MedicationSlot> result = service.setEnabledSlots(userId, Set.of());

            // then
            assertThat(result).isEmpty();
            assertThat(setting.getEnabledSlots()).isEmpty();
            verify(settings, never()).save(any());
        }

        @Test
        @DisplayName("다른 날짜에 전체 비활성화하면 빈 스냅샷을 저장하고 과거 설정은 유지한다")
        void savesEmptySnapshotOnLaterDate() {
            // given
            MedicationSetting previous = snapshot(today.minusDays(1), Set.of(MedicationSlot.NOON));
            givenLatest(Optional.of(previous));

            // when
            service.setEnabledSlots(userId, Set.of());

            // then
            ArgumentCaptor<MedicationSetting> captor = ArgumentCaptor.forClass(MedicationSetting.class);
            verify(settings).save(captor.capture());
            assertThat(captor.getValue().getEffectiveDate()).isEqualTo(today);
            assertThat(captor.getValue().getEnabledSlots()).isEmpty();
            assertThat(previous.getEnabledSlots()).containsExactly(MedicationSlot.NOON);
        }

        @Test
        @DisplayName("활성 슬롯이 동일하면 새 스냅샷을 저장하지 않는다")
        void unchangedSettingDoesNotSave() {
            // given
            MedicationSetting previous = snapshot(today.minusDays(1), Set.of(MedicationSlot.NOON));
            givenLatest(Optional.of(previous));

            // when
            List<MedicationSlot> result = service.setEnabledSlots(userId, Set.of(MedicationSlot.NOON));

            // then
            assertThat(result).containsExactly(MedicationSlot.NOON);
            verify(settings, never()).save(any());
        }
    }

    private void givenLatest(Optional<MedicationSetting> setting) {
        when(settings.findFirstByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(userId, today))
                .thenReturn(setting);
    }

    private MedicationSetting snapshot(LocalDate date, Set<MedicationSlot> slots) {
        return new MedicationSetting(userId, date, slots);
    }
}