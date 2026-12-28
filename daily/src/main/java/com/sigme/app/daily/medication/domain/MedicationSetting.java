package com.sigme.app.daily.medication.domain;

import com.sigme.app.daily.common.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * 회원별 특정 기록일부터 적용하는 활성 복약 슬롯 전체 스냅샷. enabledSlots는 JSONB로 저장하고 빈 집합은 복약 슬롯 없음이다.
 */
@Getter
@Entity
@Table(name = "medication_setting_history", uniqueConstraints = @UniqueConstraint(
        name = "uk_medication_setting_history_user_date", columnNames = {"user_id", "effective_date"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MedicationSetting extends BaseEntity {
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "effective_date", nullable = false, updatable = false)
    private LocalDate effectiveDate;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "enabled_slots", nullable = false, columnDefinition = "jsonb")
    private Set<MedicationSlot> enabledSlots;

    /**
     * 특정 기록일의 전체 슬롯 설정 스냅샷을 생성한다.
     *
     * @param userId 인증된 회원 UUID
     * @param effectiveDate 설정이 처음 적용되는 기록일
     * @param enabledSlots 활성화된 슬롯 전체 집합
     */
    public MedicationSetting(UUID userId, LocalDate effectiveDate, Set<MedicationSlot> enabledSlots) {
        this.userId = Objects.requireNonNull(userId);
        this.effectiveDate = Objects.requireNonNull(effectiveDate);
        changeEnabledSlots(enabledSlots);
    }

    /**
     * 같은 기록일 스냅샷의 활성 슬롯 전체를 교체한다.
     *
     * @param enabledSlots 새 활성 슬롯 전체 집합
     */
    public void changeEnabledSlots(Set<MedicationSlot> enabledSlots) {
        this.enabledSlots = Set.copyOf(enabledSlots);
    }

    /**
     * 외부에서 엔티티의 설정을 직접 수정할 수 없도록 복사본을 반환한다.
     *
     * @return 변경 불가능한 활성 슬롯 집합
     */
    public Set<MedicationSlot> getEnabledSlots() {
        return Set.copyOf(enabledSlots);
    }
}
