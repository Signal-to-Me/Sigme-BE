package com.sigme.app.daily.medication;

import com.sigme.app.daily.application.DailyDatePolicy;
import com.sigme.app.daily.common.exception.ErrorCode;
import com.sigme.app.daily.common.exception.SigmeException;
import com.sigme.app.daily.medication.application.MedicationService;
import com.sigme.app.daily.medication.application.MedicationState;
import com.sigme.app.daily.medication.domain.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MedicationServiceTest {

    @Mock
    private MedicationSettingRepository settings;
    @Mock
    private MedicationRecordRepository records;
    @Mock
    private DailyDatePolicy datePolicy;
    @InjectMocks
    private MedicationService service;

    private final UUID userId = UUID.randomUUID();
    private final LocalDate date = LocalDate.of(2026, 12, 25);
    private final Instant tappedAt = Instant.parse("2026-12-25T09:00:00Z");

    @Nested
    @DisplayName("getMedicationStates")
    class GetMedicationStates {
        @Test
        @DisplayName("현재 날짜가 아니라 선택 날짜의 설정과 기록을 조회한다")
        void usesSelectedDate() {
            // given
            givenSlots(Set.of(MedicationSlot.NOON));
            when(records.findAllByUserIdAndRecordDate(userId, date)).thenReturn(List.of());

            // when
            List<MedicationState> result = service.getMedicationStates(userId, date);

            // then
            assertThat(result).extracting(MedicationState::slotCode).containsExactly(MedicationSlot.NOON);
            verify(records).findAllByUserIdAndRecordDate(userId, date);
            verifyNoInteractions(datePolicy);
        }

        @Test
        @DisplayName("설정에서 빠진 기존 기록도 포함하고 기록 없는 슬롯은 미체크로 반환한다")
        void mergesRecordsAndEnabledSlots() {
            // given
            givenSlots(Set.of(MedicationSlot.MORNING, MedicationSlot.EVENING));
            MedicationRecord record = new MedicationRecord(userId, date, MedicationSlot.NOON);
            record.check(tappedAt);
            when(records.findAllByUserIdAndRecordDate(userId, date)).thenReturn(List.of(record));

            // when
            List<MedicationState> result = service.getMedicationStates(userId, date);

            // then
            assertThat(result).extracting(MedicationState::slotCode)
                    .containsExactly(MedicationSlot.MORNING, MedicationSlot.NOON, MedicationSlot.EVENING);
            assertThat(result.get(1).checked()).isTrue();
            assertThat(result.get(1).checkedAt()).isEqualTo(tappedAt);
            assertThat(result.getFirst().checked()).isFalse();
            assertThat(result.getFirst().checkedAt()).isNull();
            verify(records, never()).save(any());
        }

        @Test
        @DisplayName("빈 스냅샷과 기록 없음이면 빈 목록을 반환하며 쓰기가 발생하지 않는다")
        void emptySnapshot() {
            // given
            givenSlots(Set.of());
            when(records.findAllByUserIdAndRecordDate(userId, date)).thenReturn(List.of());

            // when
            List<MedicationState> result = service.getMedicationStates(userId, date);

            // then
            assertThat(result).isEmpty();
            verify(records, never()).save(any());
            verify(settings, never()).save(any());
        }
    }

    @Nested
    @DisplayName("setChecked")
    class SetChecked {
        @Test
        @DisplayName("최초 체크는 활성 슬롯의 기록을 한 건 생성한다")
        void createsNewRecord() {
            // given
            givenRecord(Optional.empty());
            givenSlots(Set.of(MedicationSlot.NOON));

            // when
            service.setChecked(userId, date, MedicationSlot.NOON, true, tappedAt);

            // then
            ArgumentCaptor<MedicationRecord> captor = ArgumentCaptor.forClass(MedicationRecord.class);
            verify(records).save(captor.capture());
            MedicationRecord saved = captor.getValue();
            assertThat(saved.getUserId()).isEqualTo(userId);
            assertThat(saved.getRecordDate()).isEqualTo(date);
            assertThat(saved.getSlot()).isEqualTo(MedicationSlot.NOON);
            assertThat(saved.getCheckedAt()).isEqualTo(tappedAt);
            assertThat(saved.isChecked()).isTrue();
        }

        @Test
        @DisplayName("기록 없는 활성 슬롯의 미체크 요청은 저장하지 않는다")
        void uncheckWithoutExistingRecord() {
            // given
            givenRecord(Optional.empty());
            givenSlots(Set.of(MedicationSlot.NOON));

            // when
            service.setChecked(userId, date, MedicationSlot.NOON, false, null);

            // then
            verify(records, never()).save(any());
        }

        @Test
        @DisplayName("기존 기록은 설정 조회 없이 체크 해제하고 저장 호출을 하지 않는다")
        void unchecksExistingRecord() {
            // given
            MedicationRecord existing = new MedicationRecord(userId, date, MedicationSlot.NOON);
            existing.check(tappedAt);
            givenRecord(Optional.of(existing));

            // when
            service.setChecked(userId, date, MedicationSlot.NOON, false, null);

            // then
            assertThat(existing.isChecked()).isFalse();
            assertThat(existing.getCheckedAt()).isNull();
            verify(records, never()).save(any());
            verifyNoInteractions(settings);
        }

        @Nested
        @DisplayName("실패 - 비즈니스 로직")
        class BusinessLogicFailure {
            @Test
            @DisplayName("해당 날짜에 비활성 슬롯이고 기록도 없으면 저장하지 않는다")
            void inactiveSlot() {
                // given
                givenRecord(Optional.empty());
                givenSlots(Set.of());

                // when & then
                assertThatThrownBy(() -> service.setChecked(userId, date, MedicationSlot.NOON, true, tappedAt))
                        .isInstanceOfSatisfying(SigmeException.class,
                                e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.DAILY_ITEM_NOT_FOUND));
                verify(records, never()).save(any());
            }

            @Test
            @DisplayName("체크 시각이 없으면 조회나 저장 전에 요청을 거절한다")
            void missingTappedAt() {
                // when & then
                assertThatThrownBy(() -> service.setChecked(userId, date, MedicationSlot.NOON, true, null))
                        .isInstanceOfSatisfying(SigmeException.class,
                                e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
                verifyNoInteractions(settings, records);
            }
        }
    }

    private void givenSlots(Set<MedicationSlot> slots) {
        when(settings.findFirstByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(userId, date))
                .thenReturn(Optional.of(new MedicationSetting(userId, date.minusDays(1), slots)));
    }

    private void givenRecord(Optional<MedicationRecord> record) {
        when(records.findByUserIdAndRecordDateAndSlot(userId, date, MedicationSlot.NOON)).thenReturn(record);
    }
}