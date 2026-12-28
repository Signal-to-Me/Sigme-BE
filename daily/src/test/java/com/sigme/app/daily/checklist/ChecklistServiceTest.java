package com.sigme.app.daily.checklist;

import com.sigme.app.daily.checklist.application.ChecklistItemNotFoundException;
import com.sigme.app.daily.checklist.application.ChecklistService;
import com.sigme.app.daily.checklist.application.ChecklistState;
import com.sigme.app.daily.checklist.domain.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChecklistServiceTest {

    @Mock
    private ChecklistItemRepository items;
    @Mock
    private ChecklistRecordRepository records;
    @InjectMocks
    private ChecklistService service;

    private final UUID userId = UUID.randomUUID();
    private final LocalDate date = LocalDate.of(2026, 12, 20);
    private final Instant tappedAt = Instant.parse("2026-12-20T09:00:00Z");
    private final ChecklistItem sleep = ChecklistFixture.item("SLEEP_6H", "6시간 이상 수면", (short) 1);
    private final ChecklistItem meal = ChecklistFixture.item("MEAL_ADEQUATE", "적절한 양의 식사", (short) 2);

    @Nested
    @DisplayName("getChecklistStates")
    class GetChecklistStates {
        @Test
        @DisplayName("기록 없는 마스터 항목도 미체크 상태로 표시 순서대로 반환한다")
        void returnsAllItems() {
            // given
            ChecklistRecord record = new ChecklistRecord(userId, date, meal);
            record.check(tappedAt);
            when(items.findAll()).thenReturn(List.of(meal, sleep));
            when(records.findAllByUserIdAndRecordDate(userId, date)).thenReturn(List.of(record));

            // when
            List<ChecklistState> result = service.getChecklistStates(userId, date);

            // then
            assertThat(result).extracting(ChecklistState::itemCode).containsExactly("SLEEP_6H", "MEAL_ADEQUATE");
            assertThat(result.getFirst().checked()).isFalse();
            assertThat(result.getFirst().checkedAt()).isNull();
            assertThat(result.getLast().checked()).isTrue();
            assertThat(result.getLast().checkedAt()).isEqualTo(tappedAt);
            verify(records, never()).save(any());
        }
    }

    @Nested
    @DisplayName("setChecked")
    class SetChecked {
        @Test
        @DisplayName("최초 체크는 선택한 항목의 기록을 생성한다")
        void createsRecord() {
            // given
            when(records.findByUserIdAndRecordDateAndItem_ItemCode(userId, date, "SLEEP_6H"))
                    .thenReturn(Optional.empty());
            when(items.findByItemCode("SLEEP_6H")).thenReturn(Optional.of(sleep));

            // when
            service.setChecked(userId, date, "SLEEP_6H", true, tappedAt);

            // then
            ArgumentCaptor<ChecklistRecord> captor = ArgumentCaptor.forClass(ChecklistRecord.class);
            verify(records).save(captor.capture());
            assertThat(captor.getValue().getItemCode()).isEqualTo("SLEEP_6H");
            assertThat(captor.getValue().isChecked()).isTrue();
            assertThat(captor.getValue().getCheckedAt()).isEqualTo(tappedAt);
        }

        @Test
        @DisplayName("기존 기록은 변경 감지 대상이므로 save를 호출하지 않는다")
        void updatesExisting() {
            // given
            ChecklistRecord existing = new ChecklistRecord(userId, date, sleep);
            ReflectionTestUtils.setField(existing, "id", 1L);
            existing.check(tappedAt);
            when(records.findByUserIdAndRecordDateAndItem_ItemCode(userId, date, "SLEEP_6H"))
                    .thenReturn(Optional.of(existing));

            // when
            service.setChecked(userId, date, "SLEEP_6H", false, null);

            // then
            assertThat(existing.isChecked()).isFalse();
            assertThat(existing.getCheckedAt()).isNull();
            verify(records, never()).save(any());
            verifyNoInteractions(items);
        }

        @Test
        @DisplayName("존재하지 않는 항목은 예외가 발생하고 저장하지 않는다")
        void rejectsUnknownItem() {
            // given
            when(records.findByUserIdAndRecordDateAndItem_ItemCode(userId, date, "UNKNOWN"))
                    .thenReturn(Optional.empty());
            when(items.findByItemCode("UNKNOWN")).thenReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> service.setChecked(userId, date, "UNKNOWN", true, tappedAt))
                    .isInstanceOf(ChecklistItemNotFoundException.class);
            verify(records, never()).save(any());
        }
    }
}