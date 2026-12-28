package com.sigme.app.daily.checklist.application;

import com.sigme.app.daily.checklist.domain.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 고정 체크리스트 항목과 회원별 날짜 기록의 조회 및 저장을 담당한다.
 */
@Service
@RequiredArgsConstructor
public class ChecklistService {
    private final ChecklistItemRepository items;
    private final ChecklistRecordRepository records;

    /**
     * 기록 없는 항목도 미체크 상태로 포함하여 고정 항목 전체를 반환한다.
     *
     * @param userId 인증된 회원 UUID
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @return 표시 순서대로 정렬된 체크리스트 상태
     */
    @Transactional(readOnly = true)
    public List<ChecklistState> getChecklistStates(UUID userId, LocalDate recordDate) {
        // 고정 체크리스트 9개와 선택 날짜의 기록을 합쳐 표시 순서대로 반환한다.
        // 기록이 없는 항목도 미체크 상태로 포함한다
        List<ChecklistItem> availableItems = items.findAll();

        List<ChecklistRecord> userRecords = records.findAllByUserIdAndRecordDate(userId, recordDate);
        Map<String, ChecklistRecord> userRecordMap = userRecords.stream().collect(Collectors.toMap(ChecklistRecord::getItemCode, r -> r));
        return availableItems.stream()
                .map(item -> {
                    ChecklistRecord record = userRecordMap.get(item.getItemCode());
                    return record != null
                            ? ChecklistState.from(record)
                            : ChecklistState.of(item);
                }).sorted(Comparator.comparing(ChecklistState::displayOrder))
                .toList();
    }

    /**
     * 체크리스트의 회원·기록일·항목별 목표 상태를 저장한다. 기존 행은 변경 감지로 갱신한다.
     *
     * @param userId 인증된 회원 UUID
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @param itemCode 체크리스트 항목 코드
     * @param checked 목표 체크 상태(true: 체크, false: 해제)
     * @param tappedAt 사용자가 실제로 체크한 시각; 해제할 때는 null 가능
     */
    @Transactional
    public void setChecked(UUID userId, LocalDate recordDate, String itemCode, boolean checked, Instant tappedAt) {
        ChecklistRecord record = records.findByUserIdAndRecordDateAndItem_ItemCode(userId, recordDate, itemCode)
                .orElseGet(() -> {
                    ChecklistItem item = items.findByItemCode(itemCode)
                            .orElseThrow(() -> new ChecklistItemNotFoundException(itemCode));
                    return new ChecklistRecord(userId, recordDate, item);
                });
        if (checked) {
            record.check(tappedAt);
        } else {
            record.uncheck();
        }
        if (record.getId() == null) records.save(record);
    }

    /**
     * 해당 기록일에 실제 체크된 항목이 있는지 조회한다.
     *
     * @param userId 인증된 회원 UUID
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @return 체크된 행이 하나라도 있으면 true
     */
    @Transactional(readOnly = true)
    public boolean hasCheckedRecord(UUID userId, LocalDate recordDate) {
        return records.existsByUserIdAndRecordDateAndCheckedTrue(userId, recordDate);
    }

    /**
     * 기간 안에서 체크된 행이 있는 기록일을 중복 없이 구한다.
     *
     * @param userId 인증된 회원 UUID
     * @param start 조회 시작 기록일(포함)
     * @param end 조회 종료 기록일(포함)
     * @return 오름차순 기록일 집합
     */
    @Transactional(readOnly = true)
    public Set<LocalDate> getCheckedDates(UUID userId, LocalDate start, LocalDate end) {
        return records.findAllByUserIdAndRecordDateBetweenAndCheckedTrue(userId, start, end).stream()
                .map(ChecklistRecord::getRecordDate)
                .collect(Collectors.toCollection(TreeSet::new));
    }
}
