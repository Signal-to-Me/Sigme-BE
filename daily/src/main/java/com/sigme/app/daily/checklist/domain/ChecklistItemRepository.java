package com.sigme.app.daily.checklist.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 공통 체크리스트 마스터 항목의 저장소.
 */
public interface ChecklistItemRepository extends JpaRepository<ChecklistItem, String> {
    /**
     * 고정 항목 코드로 마스터 항목을 찾는다.
     *
     * @param itemCode 체크리스트 항목 코드
     * @return 존재하는 항목 또는 빈 Optional
     */
    Optional<ChecklistItem> findByItemCode(String itemCode);
}