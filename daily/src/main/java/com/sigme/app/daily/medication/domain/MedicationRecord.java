package com.sigme.app.daily.medication.domain;

import com.sigme.app.daily.common.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * 복약 항목 하나의 회원별 일일 체크 기록. 해제해도 행과 식별자는 유지하며 체크 시각은 비운다.
 */
@Getter
@Entity
@Table(name = "medication_record", uniqueConstraints = @UniqueConstraint(
        name = "uk_medication_record_user_date_slot", columnNames = {"user_id", "record_date", "slot_code"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MedicationRecord extends BaseEntity {
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "record_date", nullable = false, updatable = false)
    private LocalDate recordDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "slot_code", nullable = false, updatable = false, length = 20)
    private MedicationSlot slot;

    @Column(name = "is_checked", nullable = false)
    private boolean checked;

    @Column(name = "checked_at")
    private Instant checkedAt;

    /**
     * 새 복약 기록을 미체크 상태로 생성한다.
     *
     * @param userId 인증된 회원 UUID
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @param slot 복약 시간대 코드
     */
    public MedicationRecord(UUID userId, LocalDate recordDate, MedicationSlot slot) {
        this.userId = Objects.requireNonNull(userId);
        this.recordDate = Objects.requireNonNull(recordDate);
        this.slot = Objects.requireNonNull(slot);
    }

    /**
     * 체크 상태로 변경하고 실제 탭 시각을 저장한다.
     *
     * @param tappedAt 필수 체크 시각
     */
    public void check(Instant tappedAt) {
        this.checkedAt = Objects.requireNonNull(tappedAt, "tappedAt");
        this.checked = true;
    }

    /**
     * 기존 행은 유지한 채 미체크 상태로 바꾸고 체크 시각을 null로 초기화한다.
     */
    public void uncheck() {
        this.checked = false;
        this.checkedAt = null;
    }
}
