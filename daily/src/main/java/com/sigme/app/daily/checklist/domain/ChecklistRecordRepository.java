package com.sigme.app.daily.checklist.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 체크리스트 기록의 회원·기록일 단위 저장소.
 */
public interface ChecklistRecordRepository extends JpaRepository<ChecklistRecord, Long> {

    /**
     * 해당 회원과 기록일의 저장된 행을 조회한다.
     *
     * @param userId 인증된 회원 UUID
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @return 해당 날짜의 모든 기록(미체크 행 포함)
     */
    List<ChecklistRecord> findAllByUserIdAndRecordDate(UUID userId, LocalDate recordDate);

    /**
     * 유일 키인 회원·기록일·항목으로 한 건의 기존 기록을 찾는다.
     *
     * @param userId 인증된 회원 UUID
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @param itemCode 체크리스트 항목 코드
     * @return 기록이 있으면 해당 행, 없으면 빈 Optional
     */
    Optional<ChecklistRecord> findByUserIdAndRecordDateAndItem_ItemCode(UUID userId, LocalDate recordDate, String itemCode);

    /**
     * 해당 회원의 날짜에 실제 체크된 행이 있는지 확인한다.
     *
     * @param userId 인증된 회원 UUID
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @return 체크된 행이 하나라도 있으면 true
     */
    boolean existsByUserIdAndRecordDateAndCheckedTrue(UUID userId, LocalDate recordDate);

    /**
     * 기간 내 실제 체크된 행을 한 번에 조회한다.
     *
     * @param userId 인증된 회원 UUID
     * @param start 조회 시작 기록일(포함)
     * @param end 조회 종료 기록일(포함)
     * @return 기간 내 체크된 기록 목록
     */
    List<ChecklistRecord> findAllByUserIdAndRecordDateBetweenAndCheckedTrue(
            UUID userId, LocalDate start, LocalDate end);
}
