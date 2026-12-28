package com.sigme.app.daily.medication.application;

import com.sigme.app.daily.application.DailyDatePolicy;
import com.sigme.app.daily.common.exception.ErrorCode;
import com.sigme.app.daily.common.exception.SigmeException;
import com.sigme.app.daily.medication.domain.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 복약 슬롯의 날짜별 설정 스냅샷과 복약 체크 기록을 조회·변경한다.
 */
@Service
@RequiredArgsConstructor
public class MedicationService {
    private final MedicationSettingRepository settings;
    private final MedicationRecordRepository records;
    private final DailyDatePolicy datePolicy;

    /**
     * 현재 기록일에 적용되는 복약 활성 슬롯을 조회한다.
     *
     * @param userId 인증된 회원 UUID
     * @return 표시 순서대로 정렬된 활성 슬롯; 없으면 빈 목록
     */
    @Transactional(readOnly = true)
    public List<MedicationSlot> getEnabledSlots(UUID userId) {
        return findEnabledSlots(userId, datePolicy.today()).stream()
                .sorted(Comparator.comparing(MedicationSlot::getDisplayOrder))
                .toList();
    }

    /**
     * 오늘의 전체 활성 슬롯을 교체한다. 같은 기록일은 수정하고 이후 날짜 변경은 새 스냅샷으로 저장한다.
     *
     * @param userId 인증된 회원 UUID
     * @param slots 활성화할 슬롯 전체 집합; 빈 집합은 전체 비활성화
     * @return 변경 후 활성 슬롯의 표시 순서 목록
     */
    @Transactional
    public List<MedicationSlot> setEnabledSlots(UUID userId, Set<MedicationSlot> slots) {
        LocalDate effectiveDate = datePolicy.today();
        Set<MedicationSlot> requested = Set.copyOf(slots);
        Optional<MedicationSetting> latest = settings
                .findFirstByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(userId, effectiveDate);

        // 같은 날짜에 설정을 다시 바꾸면 그 날짜의 스냅샷을 수정한다.
        // 이전 날짜 스냅샷만 있다면 이전 날짜는 그대로 보존하고 새 날짜 스냅샷을 저장한다.
        // 요청과 기존 활성 슬롯이 같으면 저장하지 않는다. 빈 목록은 복약 슬롯 없음이다.
        // 아래 로직은 기존 설정 저장 코드의 스냅샷 버전이다.
        Set<MedicationSlot> previous = latest.map(MedicationSetting::getEnabledSlots).orElse(Set.of());
        if (!previous.equals(requested)) {
            if (latest.isPresent() && latest.get().getEffectiveDate().equals(effectiveDate)) {
                latest.get().changeEnabledSlots(requested);
            } else {
                settings.save(new MedicationSetting(userId, effectiveDate, requested));
            }
        }
        return requested.stream()
                .sorted(Comparator.comparing(MedicationSlot::getDisplayOrder))
                .toList();
    }

    /**
     * 선택 기록일 이하의 가장 최근 설정 스냅샷에서 활성 슬롯을 가져온다. 빈 스냅샷은 그대로 유지한다.
     *
     * @param userId 인증된 회원 UUID
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @return 선택 날짜에 유효한 활성 슬롯 집합
     */
    private Set<MedicationSlot> findEnabledSlots(UUID userId, LocalDate recordDate) {
        return settings.findFirstByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(userId, recordDate)
                .map(MedicationSetting::getEnabledSlots)
                .orElse(Set.of());
    }

    /**
     * 선택 날짜 설정의 활성 슬롯과 그 날짜에 남아 있는 기록 슬롯을 합쳐 조회한다. 조회만으로 기록을 생성하지 않는다.
     *
     * @param userId 인증된 회원 UUID
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @return 표시 순서의 슬롯 상태; 기록이 없으면 미체크 상태
     */
    @Transactional(readOnly = true)
    public List<MedicationState> getMedicationStates(UUID userId, LocalDate recordDate) {
        Set<MedicationSlot> enabledSlots = findEnabledSlots(userId, recordDate);
        List<MedicationRecord> dailyRecords = records.findAllByUserIdAndRecordDate(userId, recordDate);

        Map<MedicationSlot, MedicationRecord> recordMap = dailyRecords.stream()
                .collect(Collectors.toMap(MedicationRecord::getSlot, record -> record));

        // 선택 날짜의 활성 슬롯 또는 기록이 있는 슬롯만 표시한다.
        return Arrays.stream(MedicationSlot.values())
                .filter(slot -> enabledSlots.contains(slot) || recordMap.containsKey(slot))
                .map(slot -> {
                    MedicationRecord record = recordMap.get(slot);
                    return record != null
                            ? MedicationState.from(record)
                            : MedicationState.of(slot);
                })
                .sorted(Comparator.comparing(MedicationState::displayOrder))
                .toList();
    }

    /**
     * 기존 기록은 변경 감지로 수정하며, 기록 없는 활성 슬롯은 최초 체크 때만 저장한다.
     *
     * @param userId 인증된 회원 UUID
     * @param recordDate 조회·수정할 데일리 기록일(한국 시간 오전 5시 기준)
     * @param slot 복약 시간대 코드
     * @param checked 목표 체크 상태(true: 체크, false: 해제)
     * @param tappedAt 사용자가 실제로 체크한 시각; 해제할 때는 null 가능
     * @throws SigmeException 비활성 슬롯의 신규 저장 또는 체크 시각 누락
     */
    @Transactional
    public void setChecked(UUID userId, LocalDate recordDate, MedicationSlot slot, boolean checked, Instant tappedAt) {
        if (checked && tappedAt == null) {
            throw new SigmeException(ErrorCode.INVALID_REQUEST);
        }

        Optional<MedicationRecord> existing = records.findByUserIdAndRecordDateAndSlot(userId, recordDate, slot);
        if (existing.isPresent()) {
            MedicationRecord record = existing.get();
            if (checked) {
                record.check(tappedAt);
            } else {
                record.uncheck();
            }
            return;
        }

        if (!findEnabledSlots(userId, recordDate).contains(slot)) {
            throw new SigmeException(ErrorCode.DAILY_ITEM_NOT_FOUND);
        }

        // 아직 기록이 없다면 이미 미체크 상태다. 체크 요청일 때만 행을 만든다.
        if (checked) {
            MedicationRecord record = new MedicationRecord(userId, recordDate, slot);
            record.check(tappedAt);
            records.save(record);
        }
    }

    /**
     * 해당 기록일에 실제 체크된 복약 기록이 있는지 조회한다.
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
     * 기간 안에서 체크된 복약 기록이 있는 날짜를 중복 없이 구한다.
     *
     * @param userId 인증된 회원 UUID
     * @param start 조회 시작 기록일(포함)
     * @param end 조회 종료 기록일(포함)
     * @return 오름차순 기록일 집합
     */
    @Transactional(readOnly = true)
    public Set<LocalDate> getCheckedDates(UUID userId, LocalDate start, LocalDate end) {
        return records.findAllByUserIdAndRecordDateBetweenAndCheckedTrue(userId, start, end).stream()
                .map(MedicationRecord::getRecordDate)
                .collect(Collectors.toCollection(TreeSet::new));
    }
}
