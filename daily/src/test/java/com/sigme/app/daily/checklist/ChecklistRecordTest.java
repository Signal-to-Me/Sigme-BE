package com.sigme.app.daily.checklist;

import com.sigme.app.daily.checklist.domain.ChecklistItem;
import com.sigme.app.daily.checklist.domain.ChecklistRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class ChecklistRecordTest {

    private final LocalDate date = LocalDate.of(2026, 12, 20);
    private final Instant tappedAt = Instant.parse("2026-12-21T04:15:00Z");
    private final ChecklistItem item = ChecklistFixture.item("SLEEP_6H", "6시간 이상 수면", (short) 1);

    @Nested
    @DisplayName("check")
    class Check {
        @Test
        @DisplayName("체크 여부와 실제 탭 시각을 저장한다")
        void success() {
            // given
            ChecklistRecord record = createRecord();

            // when
            record.check(tappedAt);

            // then
            assertThat(record.isChecked()).isTrue();
            assertThat(record.getCheckedAt()).isEqualTo(tappedAt);
            assertThat(record.getRecordDate()).isEqualTo(date);
            assertThat(record.getItemCode()).isEqualTo(item.getItemCode());
        }

        @Test
        @DisplayName("시각이 null이면 기존 체크 상태와 시각을 변경하지 않는다")
        void missingTappedAt() {
            // given
            ChecklistRecord record = createRecord();
            record.check(tappedAt);

            // when & then
            assertThatNullPointerException().isThrownBy(() -> record.check(null));
            assertThat(record.isChecked()).isTrue();
            assertThat(record.getCheckedAt()).isEqualTo(tappedAt);
        }
    }

    @Nested
    @DisplayName("uncheck")
    class Uncheck {
        @Test
        @DisplayName("해제 시 체크 시각만 비우고 기록일과 항목을 유지한다")
        void preservesIdentity() {
            // given
            ChecklistRecord record = createRecord();
            record.check(tappedAt);

            // when
            record.uncheck();

            // then
            assertThat(record.isChecked()).isFalse();
            assertThat(record.getCheckedAt()).isNull();
            assertThat(record.getRecordDate()).isEqualTo(date);
            assertThat(record.getItemCode()).isEqualTo(item.getItemCode());
        }
    }

    private ChecklistRecord createRecord() {
        return new ChecklistRecord(UUID.randomUUID(), date, item);
    }
}