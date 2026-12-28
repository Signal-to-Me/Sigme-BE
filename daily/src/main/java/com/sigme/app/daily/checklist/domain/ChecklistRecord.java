package com.sigme.app.daily.checklist.domain;

import com.sigme.app.daily.common.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * 체크리스트 항목 하나의 회원별 일일 체크 기록. 해제해도 행과 식별자는 유지하며 체크 시각은 비운다.
 */
@Getter
@Entity
@Table(name = "checklist_record", uniqueConstraints = @UniqueConstraint(
        name = "uk_daily_record_user_date_item", columnNames = {"user_id", "record_date", "item_code"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChecklistRecord extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "record_date", nullable = false, updatable = false)
    private LocalDate recordDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_code", nullable = false, updatable = false,
        foreignKey = @ForeignKey(name = "fk_daily_record_item"))
    private ChecklistItem item;

    @ColumnDefault("false")
    @Column(name = "is_checked", nullable = false)
    private boolean checked;

    @Column(name = "checked_at")
    private Instant checkedAt;

    /**
     * 새 체크리스트 기록을 미체크 상태로 생성한다.
     *
     * @param userId 인증된 회원 UUID
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @param item 공통 체크리스트 마스터 항목
     */
    public ChecklistRecord(UUID userId, LocalDate recordDate, ChecklistItem item) {
        this.userId = Objects.requireNonNull(userId);
        this.recordDate = Objects.requireNonNull(recordDate);
        this.item = Objects.requireNonNull(item);
    }

    /**
     * 연관된 마스터 항목의 고유 코드를 반환한다.
     *
     * @return 체크리스트 항목 코드
     */
    public String getItemCode() {
        return item.getItemCode();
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
