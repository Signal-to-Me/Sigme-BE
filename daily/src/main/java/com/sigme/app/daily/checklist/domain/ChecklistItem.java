package com.sigme.app.daily.checklist.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * 공통 체크리스트 마스터 항목. itemCode는 고정 식별자, category는 그룹, defaultLabel은 표시명, displayOrder는 표시 순서다.
 */
@Getter
@Entity
@Table(name = "checklist_item", uniqueConstraints = @UniqueConstraint(
        name = "uk_checklist_item_order", columnNames = {"category", "display_order"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChecklistItem {

    @Id
    @Column(name = "item_code", length = 50, nullable = false, updatable = false)
    private String itemCode;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "category", length = 20, nullable = false, updatable = false)
    private ChecklistCategory category;

    @Column(name = "default_label", length = 100, nullable = false)
    private String defaultLabel;

    @Column(name = "display_order", nullable = false)
    private short displayOrder;
}
