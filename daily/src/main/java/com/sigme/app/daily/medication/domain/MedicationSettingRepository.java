package com.sigme.app.daily.medication.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * 기록일별 복약 설정 스냅샷을 저장하고 조회한다.
 */
public interface MedicationSettingRepository extends JpaRepository<MedicationSetting, Long> {
    /**
     * 선택 기록일 이하의 최신 스냅샷 한 건을 찾는다.
     *
     * @param userId 인증된 회원 UUID
     * @param effectiveDate 조회 기준 기록일
     * @return 가장 최근 적용 설정 또는 빈 Optional
     */
    Optional<MedicationSetting> findFirstByUserIdAndEffectiveDateLessThanEqualOrderByEffectiveDateDesc(
            UUID userId, LocalDate effectiveDate);
}
