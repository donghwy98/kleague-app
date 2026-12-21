# 2개월차: 회원가입·로그인, 직관 기록, 직관 통계

## 1. 패치 적용하기

압축을 풀면 `kleague-app` 폴더 구조 그대로 파일이 들어 있어요. 내 프로젝트 폴더에 **덮어쓰기**로 복사하세요.
(Finder에서 폴더를 합칠 때는 "병합"을 선택하거나, 터미널에서 `cp -R 패치폴더/kleague-app/. 내프로젝트폴더/`)

덮어써지는 기존 파일은 4개예요. 직접 고치신 적이 없는 파일이라 안전해요.

- `build.gradle` (보안 라이브러리 추가)
- `common/GlobalExceptionHandler.java` (400, 401, 409 처리 추가)
- `sync/SyncAdminController.java` (Swagger 인증 표시 추가)
- `src/test/resources/application.yml` (테스트용 JWT 설정 추가)

나머지는 모두 새 파일이에요.

## 2. 직접 고칠 파일 2개

직접 수정하신 적이 있는 파일이라 덮어쓰지 않고, 아래 내용만 추가하세요.

**① `src/main/resources/application.yml`** — `springdoc:` 바로 위에 추가

```yaml
jwt:
  # 32자 이상. 운영에서는 반드시 환경 변수 JWT_SECRET으로 바꾸세요.
  secret: ${JWT_SECRET:local-development-secret-key-change-me-0123456789}
  expiration-minutes: 120

app:
  # 여기 있는 이메일로 가입하면 관리자(ADMIN)가 돼요. 본인 이메일은 application-local.yml에 넣으세요.
  admin-emails: []
```

**② `src/test/java/com/kleague/api/MatchControllerTest.java`** — 클래스 위에 한 줄 추가

```java
@WebMvcTest(MatchController.class)
@AutoConfigureMockMvc(addFilters = false)  // 컨트롤러 동작만 보려고 보안 필터는 끔
@Import(AppConfig.class)
class MatchControllerTest {
```

import도 추가: `import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;`

## 3. 관리자 계정 설정 (동기화 API용)

이제 `/admin/**`은 관리자만 호출할 수 있어요. `application-local.yml`에 본인 이메일을 추가하세요.

```yaml
api-football:
  api-key: 발급받은키

app:
  admin-emails:
    - 내이메일@example.com
```

이 이메일로 회원가입하면 ADMIN 권한이 생겨요. 매일 새벽 자동 동기화는 로그인과 상관없이 그대로 돌아가요.

## 4. 실행하고 Swagger로 해 보기

1. Gradle 새로고침(코끼리 아이콘) → 애플리케이션 재시작
2. `GET /teams` → 응원 팀 `id` 확인
3. `POST /auth/signup` → 회원가입

   ```json
   { "email": "내이메일@example.com", "password": "password1234", "nickname": "축구팬", "favoriteTeamId": 1 }
   ```
4. `POST /auth/login` → 응답의 `accessToken` 복사
5. Swagger 오른쪽 위 **Authorize** → 토큰 붙여넣기 → Authorize
6. `POST /attendances` → `{ "matchId": 1, "seat": "N석", "memo": "첫 직관" }`
7. `GET /attendances/stats` → 나의 직관 승률 확인

## 5. 추가된 API

| 메서드 | 주소 | 로그인 | 설명 |
|---|---|---|---|
| POST | /auth/signup | X | 회원가입 |
| POST | /auth/login | X | 로그인, JWT 발급 |
| GET | /me | O | 내 정보 |
| PATCH | /me/favorite-team | O | 응원팀 변경 |
| POST | /attendances | O | 직관 기록 남기기 |
| GET | /attendances | O | 내 직관 기록 목록 (페이징) |
| GET | /attendances/stats | O | 직관 통계 (승률, 많이 간 경기장) |
| PATCH | /attendances/{id} | O | 좌석·메모 수정 |
| DELETE | /attendances/{id} | O | 삭제 |
| * | /admin/** | ADMIN | 동기화 |

조회 API(`/teams`, `/matches`, `/standings`)는 로그인 없이 그대로 쓸 수 있어요.

## 6. 추가된 테이블

- **users**: id, email(유니크), password(BCrypt), nickname, favorite_team_id, role, created_at
- **attendance**: id, user_id, match_id, seat, memo, created_at, updated_at — (user_id, match_id) 유니크

## 7. 설계하면서 내린 결정 (면접 소재)

| 결정 | 이유 |
|---|---|
| 세션 대신 JWT | 서버가 로그인 상태를 저장하지 않아 서버를 여러 대로 늘리기 쉬움 |
| JWT 처리는 Spring Security OAuth2 Resource Server | 서명·만료 검증 필터를 직접 만들지 않고 검증된 구현 사용 |
| 비밀번호는 BCrypt | 같은 비밀번호도 매번 다른 해시, 느린 연산으로 무차별 대입 방어 |
| 로그인 실패 메시지 통일 | "없는 이메일"과 "틀린 비밀번호"를 구분하면 가입 여부가 노출됨 |
| 이메일 소문자로 저장 | `A@x.com`과 `a@x.com` 중복 가입 방지 |
| 남의 기록 접근 시 403 대신 404 | 그 id의 기록이 존재한다는 사실도 숨김 |
| 중복 확인 + DB 유니크 제약 둘 다 | 동시에 두 요청이 와도 유니크 제약이 최종 방어, 409로 응답 |
| 시작 전 경기는 기록 불가 | 직관 기록이라는 도메인 규칙을 서버에서 보장 |
| 경기장 통계는 DB `group by`, 승률은 Java | 단순 집계는 DB가 빠르고, 팀 기준 판정 같은 로직은 코드가 읽기 쉬움 |
| `PageResponse`로 감싸기 | Spring `Page`를 그대로 JSON으로 내보내면 형식이 바뀔 수 있음 |

## 8. 테스트

`AttendanceFlowTest`는 보안 필터까지 켠 채로 가입 → 로그인 → 기록 → 통계 흐름과 401, 403, 404, 409, 400 경우를 확인해요. 코드를 바꾸면 먼저 테스트부터 돌려 보세요.

## 9. 직접 해 볼 과제

1. 회원 탈퇴 `DELETE /me` (내 직관 기록도 함께 삭제)
2. 통계에 "시즌별 직관 횟수" 추가 (`group by m.season`)
3. 직관 기록 목록에 시즌 필터 추가 (`GET /attendances?season=2024`)
