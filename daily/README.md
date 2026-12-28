# Daily MVP 실습 뼈대

복약과 체크리스트를 독립 도메인으로 분리하고 Daily에서 두 결과를 조합한다. DB 매핑, 도메인과 서비스 로직, Controller 및 API 계약과 테스트를 구현했다. 실제 회원 인증 연동은 후속 작업이다.

## 구조

```
com.sigme.app.daily/
  checklist/
    domain/          ChecklistItem, ChecklistRecord, Repository
    application/     ChecklistService, ChecklistState
  medication/
    domain/          MedicationSlot, MedicationSetting, MedicationRecord, Repository
    application/     MedicationService, MedicationState
    presentation/    MedicationSettingsController
  application/     DailyCheckService, DailyDatePolicy, DailyActor
    result/         DailyDateResult, DailyWeekResult, ItemCheckedResult
  presentation/    DailyCheckController, 요청/응답 DTO
  common/          BaseEntity, exception/
```

| 테이블 | 책임 | 유일 키 |
| --- | --- | --- |
| checklist_item | 고정 체크리스트 9개 | item_code |
| checklist_record | 사용자의 날짜별 체크 상태 | user_id, record_date, item_code |
| medication_setting_history | 날짜별 복약 활성 슬롯 전체 스냅샷(JSONB) | user_id, effective_date |
| medication_record | 사용자별 날짜·시간대의 복약 상태 | user_id, record_date, slot_code |

복약 시간대 5개는 MedicationSlot enum으로 관리한다. 처음 가입한 사용자는 복약 설정이 없으므로 복약 영역을 표시하지 않는다. 선택한 시간대만 활성화한다. 빈 설정도 가능하다. 설정을 비활성화해도 복약 기록을 삭제하지 않는다.

MVP 날짜별 노출 규칙: 선택 날짜 이하의 가장 최근 복약 설정 스냅샷을 조회하고, 그 날짜의 기존 복약 기록과 합쳐 표시한다. 빈 스냅샷은 활성 슬롯 없음이다. 설정에서 빠진 슬롯이라도 해당 날짜에 기존 기록이 있으면 조회·수정할 수 있다. 선택 날짜에 비활성 상태이고 기존 기록도 없는 슬롯은 새로 체크할 수 없다. 주간 점은 두 도메인의 실제 체크 기록을 기준으로 한다.

## API 계약

| Method | Path | 역할 |
| --- | --- | --- |
| GET | /api/daily?date=2026-12-20 | 설정에 따른 복약 칩, 고정 체크리스트 9개 |
| GET | /api/daily/week?date=2026-12-20 | 월~일 기록 여부, 날짜 선택·주간 이동 가능 여부 |
| PUT | /api/daily/{recordDate}/items/{itemCode} | 항목 유형에 따라 해당 도메인에 체크 저장 위임 |
| GET | /api/daily/medication/settings | 활성 복약 시간대 |
| PUT | /api/daily/medication/settings | 활성 시간대 전체 교체 |

복약 설정 요청·응답 형식:

```json
{"enabledSlots":["MORNING","BEDTIME"]}
```

복약하지 않을 경우 `{"enabledSlots":[]}`를 요청한다. 기존 체크 요청 형식은 `{"checked":true,"tappedAt":"2026-12-21T12:00:00Z"}`, 해제는 `{"checked":false}`다. 해당 날짜의 복약 또는 체크리스트 중 하나라도 체크된 상태면 `hasRecord`가 true다. 날짜 조회의 `medicationChips`는 0~5개, `checklistItems`는 9개다. 인증된 회원의 UUID만 사용한다.

날짜는 한국 시간 오전 5시 기준이며 가입일부터 오늘까지 선택 가능하다. 조회는 쓰기를 발생시키지 않는다.

## 구현 확인

일별 조회·주간 조회·체크 저장, 복약 설정 조회·변경 API를 구현했다. 로컬 개발 프로필에서 Swagger UI로 API를 실행할 수 있다.

```powershell
.\gradlew.bat :daily:test --tests "*DailyApplicationTests" --tests "*DailySchemaTest"
.\gradlew.bat :daily:test --tests "*ChecklistRecordTest" --tests "*MedicationDomainTest"
.\gradlew.bat :daily:test --tests "*DailyDatePolicyTest"
```

첫 명령은 스키마와 Spring 연결 검증이다. 실제 PostgreSQL 기능·API 통합 테스트를 실행하여 동작을 검증한다. PostgreSQL 통합 테스트는 별도 테스트 DB에 `DAILY_TEST_POSTGRES_URL`, `DAILY_TEST_POSTGRES_USERNAME`, `DAILY_TEST_POSTGRES_PASSWORD`를 설정한 뒤 `.\gradlew.bat :daily:test --tests "*DailyPostgreSQLTest"`를 실행한다.

## 로컬 실행

`docker compose up -d daily-db` 후 `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`를 설정한다. `$env:SPRING_PROFILES_ACTIVE="postgres,local"`로 실행하면 루프백 전용 개발 회원을 사용한다. `.\gradlew.bat :daily:bootRun`.

V3는 복약과 체크리스트 테이블을 분리한다. V4는 복약 설정을 날짜별 전체 슬롯 스냅샷으로 이전한다. 실제 회원 인증 연동은 별도 작업이다.

## Swagger UI (local 전용)

- Swagger UI: http://localhost:8082/swagger-ui/index.html
- OpenAPI JSON: http://localhost:8082/v3/api-docs
- OpenAPI YAML: http://localhost:8082/v3/api-docs.yaml

기본 프로필에서는 API 문서와 Swagger UI를 비활성화하며, local 프로필에서만 활성화한다. local은 루프백 주소(127.0.0.1)에 바인딩하며 고정 개발 회원을 사용한다. 운영 인증을 대신하지 않는다.
