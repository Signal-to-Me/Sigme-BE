package com.sigme.app.daily.application;

import com.sigme.app.daily.application.result.DailyDateResult;
import com.sigme.app.daily.application.result.DailyWeekResult;
import com.sigme.app.daily.application.result.ItemCheckedResult;

import com.sigme.app.daily.checklist.application.ChecklistService;
import com.sigme.app.daily.medication.application.MedicationService;
import com.sigme.app.daily.medication.domain.MedicationSlot;
import com.sigme.app.daily.common.exception.ErrorCode;
import com.sigme.app.daily.common.exception.SigmeException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 날짜 정책을 적용하고 복약과 체크리스트 서비스를 조합한다. 두 도메인의 저장 책임은 각 서비스에 위임한다.
 */
@Service
@RequiredArgsConstructor
public class DailyCheckServiceImpl implements DailyCheckService {
    private final ChecklistService checklistService;
    private final MedicationService medicationService;
    private final DailyDatePolicy datePolicy;

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public DailyDateResult getDaily(DailyActor actor, LocalDate requestedDate) {
        LocalDate today = datePolicy.today();
        LocalDate recordDate = requestedDate == null ? today : requestedDate;
        datePolicy.requireSelectable(actor, recordDate, today);
        return new DailyDateResult(
                recordDate,
                today,
                actor.joinedDate(),
                medicationService.getMedicationStates(actor.userId(), recordDate),
                checklistService.getChecklistStates(actor.userId(), recordDate)
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public ItemCheckedResult setChecked(DailyActor actor, LocalDate recordDate, String itemCode, boolean checked, Instant tappedAt) {
        LocalDate today = datePolicy.today();
        datePolicy.requireSelectable(actor, recordDate, today);
        if (itemCode == null || itemCode.isBlank() || (checked && tappedAt == null)) {
            throw new SigmeException(ErrorCode.INVALID_REQUEST);
        }

        Optional<MedicationSlot> medicationSlot = Arrays.stream(MedicationSlot.values())
                .filter(slot -> slot.name().equals(itemCode))
                .findFirst();
        if (medicationSlot.isPresent()) {
            medicationService.setChecked(actor.userId(), recordDate, medicationSlot.get(), checked, tappedAt);
        } else {
            checklistService.setChecked(actor.userId(), recordDate, itemCode, checked, tappedAt);
        }

        boolean hasRecord = medicationService.hasCheckedRecord(actor.userId(), recordDate)
                || checklistService.hasCheckedRecord(actor.userId(), recordDate);
        return new ItemCheckedResult(
                recordDate,
                itemCode,
                checked,
                checked ? tappedAt : null,
                hasRecord
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public DailyWeekResult getWeek(DailyActor actor, LocalDate requestedDate) {
        LocalDate today = datePolicy.today();
        LocalDate date = requestedDate == null ? today : requestedDate;
        LocalDate weekStartDate = datePolicy.weekStart(date);
        datePolicy.requireWeek(actor, weekStartDate, today);
        LocalDate weekEndDate = weekStartDate.plusDays(6);

        Set<LocalDate> checkedDates = new HashSet<>(
                medicationService.getCheckedDates(actor.userId(), weekStartDate, weekEndDate)
        );
        checkedDates.addAll(checklistService.getCheckedDates(actor.userId(), weekStartDate, weekEndDate));

        List<DailyWeekResult.Day> days = weekStartDate.datesUntil(weekEndDate.plusDays(1))
                .map(day -> new DailyWeekResult.Day(
                        day,
                        checkedDates.contains(day),
                        datePolicy.selectable(actor, day, today),
                        day.equals(today)
                ))
                .toList();

        boolean canGoPreviousWeek = weekStartDate.isAfter(datePolicy.weekStart(actor.joinedDate()));
        boolean canGoNextWeek = weekStartDate.isBefore(datePolicy.weekStart(today));
        return new DailyWeekResult(
                weekStartDate,
                weekEndDate,
                canGoPreviousWeek,
                canGoNextWeek,
                days
        );
    }
}
