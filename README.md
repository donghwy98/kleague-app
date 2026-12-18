# K리그 경기·순위 API (1개월차)

API-Football에서 K리그 데이터를 받아 MySQL에 저장하고, 조회 API로 제공하는 Spring Boot 프로젝트예요.

- Java 21, Spring Boot 3.4, Spring Data JPA, MySQL 8, Gradle
- 매일 새벽 5시 자동 동기화 + 수동 동기화 API
- Swagger 문서: http://localhost:8080/swagger-ui.html

## 1. 준비물

- JDK 21 (IntelliJ에서 설치 가능: File → Project Structure → SDK → Download JDK)
- Docker Desktop
- API-Football 키: https://dashboard.api-football.com 에서 가입하면 무료 키를 받을 수 있어요.

## 2. IntelliJ로 열기

1. 압축을 푼다.
2. IntelliJ → **File → Open** → 압축을 푼 `kleague-app` 폴더(또는 `build.gradle`) 선택 → **Open as Project**
3. 오른쪽 아래에서 Gradle 동기화가 끝날 때까지 기다린다. (처음엔 의존성 다운로드로 몇 분 걸려요)
4. Lombok 관련 알림이 뜨면 **Enable annotation processing**을 눌러 주세요.

## 3. 실행

**MySQL 띄우기** (프로젝트 폴더 터미널에서)

```bash
docker compose up -d
```

**API 키 넣기**

IntelliJ 상단 실행 설정(KleagueApplication) → **Edit Configurations** → **Environment variables**에 추가:

```
API_FOOTBALL_KEY=발급받은_키
```

키를 `application.yml`에 직접 쓰면 GitHub에 올라가 버릴 수 있어서 환경 변수로 받아요.

**실행**: `KleagueApplication`의 main 실행 → http://localhost:8080/swagger-ui.html 접속

## 4. 처음 해 볼 것

새벽 5시까지 기다리지 말고 Swagger에서 바로 동기화해 보세요.

1. `POST /admin/sync` → 팀, 순위, 경기를 한 번에 동기화 (API 요청 3회)
2. `GET /admin/sync/logs` → 성공 여부, 저장 건수, 에러 메시지 확인
3. `GET /standings`, `GET /teams`, `GET /matches?date=2026-03-01`, `GET /teams/{id}/matches`

## 5. 먼저 확인할 것 ⚠️

- **리그 id**: `league-id: 292`를 K리그1로 넣어 두었어요. 가입 후 대시보드나 `GET /leagues?country=South-Korea`로 실제 id를 꼭 확인하세요.
- **무료 플랜 시즌 범위**: 무료 플랜은 조회 가능한 시즌이 제한될 수 있어요. 동기화 로그에 플랜·시즌 관련 에러가 보이면 `application.yml`의 `season`을 무료로 열려 있는 시즌으로 바꿔 보세요.
- **하루 100회 제한**: `sync_log`에 요청 횟수를 기록하고, 그날 100회를 다 쓰면 동기화를 건너뛰어요.

## 6. 구조

```
com.kleague
├── domain        엔티티 (Team, Match, Standing, SyncLog)
├── repository    Spring Data JPA 리포지토리
├── client        API-Football 호출 + 응답 DTO
├── sync          동기화 서비스, 스케줄러, 관리자 API
├── api           조회 API (컨트롤러, 서비스, 응답 DTO)
├── common        예외 처리
└── config        설정값, Clock
```

## 7. 설계하면서 내린 결정 (면접에서 설명할 수 있도록)

| 결정 | 이유 |
|---|---|
| `external_id` 유니크 + upsert | 같은 데이터를 여러 번 받아도 중복 없이 갱신 |
| 외부 API 호출은 트랜잭션 밖에서 | 느린 네트워크 호출 동안 DB 커넥션을 붙잡지 않기 위해 |
| 저장은 `TransactionTemplate`으로 묶음 | 중간에 실패하면 전부 롤백 |
| `SyncLog`는 별도로 저장 | 동기화가 실패해도 실패 기록은 남도록 |
| 팀·경기를 `IN` 쿼리로 한 번에 조회 | 경기마다 조회하면 쿼리가 수백 번 나가는 문제 방지 |
| 조회 쿼리에 `join fetch` | 경기 목록에서 팀 이름을 읽을 때 N+1 문제 방지 |
| `kickoff_at` 인덱스 + 범위 조회 | 날짜별 조회가 인덱스를 타도록 `DATE(kickoff_at)` 대신 `>= 시작 and < 끝` |
| 테이블 `matches`, 컬럼 `ranking`, `group_name` | `MATCH`, `RANK`, `GROUP`은 MySQL 예약어 |
| `Clock` 주입 | 테스트에서 시간을 고정할 수 있게 |

## 8. 테스트

```bash
./gradlew test
```

H2 메모리 DB로 돌아가서 MySQL 없이도 실행돼요. 외부 API는 Mockito로 가짜 응답을 넣어요.

- `SyncServiceTest`: 중복 없는 갱신, 순위 저장, 실패 기록, 하루 한도
- `MatchControllerTest`: 요청 파라미터와 JSON 응답 형태
- `MatchStatusTest`: API 상태 코드 변환

## 9. 직접 해 볼 과제

코드를 다 읽었다면 아래를 직접 만들어 보세요. 2개월차로 넘어가기 전 연습이에요.

1. `GET /matches/{id}` 경기 상세 조회 API 추가하고 테스트 작성하기
2. `ddl-auto: update`를 끄고 Flyway로 테이블 생성 스크립트 관리하기
3. 동기화가 실패하면 10분 뒤 한 번 더 시도하는 재시도 로직 넣기
