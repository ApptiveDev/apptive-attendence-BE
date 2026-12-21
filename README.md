 # apptive-attendence-BE
앱티브 내부 출결 서비스의 BE 레포지토리입니다.

관리자가 일정(세션)을 등록하고 출석 코드를 발급하면, 부원은 코드를 입력해 출석합니다.
일정 종료 시각이 되면 출석/사유 제출을 하지 않은 부원은 자동으로 `무단 결석` 처리되며, 벌점과 불참 증빙 서류를 함께 관리할 수 있습니다.

## 기술 스택

| 구분 | 사용 기술 |
| --- | --- |
| Language | Java 17 |
| Framework | Spring Boot 4.1, Spring Security, Spring Data JPA, Spring Data Redis |
| Database | PostgreSQL 17 (데이터), Redis (출석 코드) |
| Storage | Cloudflare R2 (S3 호환, 불참 증빙 서류) |
| API 문서 | springdoc-openapi (Swagger UI) |
| Infra | Docker, Docker Compose |

## 주요 기능

- **회원**: 회원가입, 폼 로그인(세션), 내 프로필 조회/수정
- **일정**: 관리자 일정 CRUD, 일정별 출석자/미출석자 조회
- **출석**: 관리자 출석 코드 발급(4자리, 10분 유효), 부원 코드 출석, 불참 사유 제출, 내 출결 조회
- **자동 결석 처리**: 일정의 `scheduleDate + endTime`에 스케줄러가 동작해 응답하지 않은 부원을 `NON_PERMITTED_ABSENT`로 기록
- **증빙 서류**: R2 Presigned URL을 발급해 클라이언트가 직접 업로드/다운로드
- **벌점**: 관리자 벌점 부여/삭제, 전체 벌점 조회
- **초기화**: 관리자 출결 데이터 전체 초기화(출결 soft delete, 벌점 삭제, R2 증빙 파일 삭제)

## 실행 방법

### 1. 사전 준비

- JDK 17 이상
- Docker / Docker Compose
- Cloudflare R2 버킷과 Access Key (증빙 서류 기능에 필요, 앱 기동 시 값이 반드시 있어야 함)

### 2. 환경 변수 설정

프로젝트 루트에 `.env` 파일을 만듭니다. `application.properties`가 `./.env`를 읽어 오므로 로컬 실행과 Docker 실행 모두 같은 파일을 사용합니다.

```properties
# Database
DATABASE_URL=jdbc:postgresql://localhost:5434/attendence_db
DATABASE_USERNAME=attendence_user
DATABASE_PASSWORD=attendence_pass

# Cloudflare R2
R2_ENDPOINT=https://<ACCOUNT_ID>.r2.cloudflarestorage.com
R2_BUCKET_NAME=
R2_ACCESS_KEY=
R2_SECRET_KEY=
```

| 변수 | 설명 |
| --- | --- |
| `DATABASE_URL` | PostgreSQL JDBC URL. 로컬 실행 시 compose의 DB 포트(`5434`)를 사용 |
| `DATABASE_USERNAME` / `DATABASE_PASSWORD` | DB 계정. `docker-compose.dev.yml`의 값과 맞춰야 함 |
| `R2_ENDPOINT` | R2 S3 API 엔드포인트 |
| `R2_BUCKET_NAME` | 증빙 서류를 저장할 버킷 이름 |
| `R2_ACCESS_KEY` / `R2_SECRET_KEY` | R2 API 토큰 |

> Redis는 별도 설정이 없으면 `localhost:6379`로 접속합니다. 다른 주소를 쓰려면 `SPRING_DATA_REDIS_HOST`, `SPRING_DATA_REDIS_PORT`를 지정하세요.

### 3-A. 로컬에서 실행 (DB/Redis만 Docker)

```bash
# PostgreSQL(5434), Redis(6379) 실행
docker compose -f docker-compose.dev.yml up -d db redis

# 애플리케이션 실행
./gradlew bootRun        # Windows: gradlew.bat bootRun
```

### 3-B. Docker Compose로 전체 실행

`Dockerfile`은 미리 빌드된 jar(`build/libs/*.jar`)를 복사하므로 먼저 jar를 빌드해야 합니다.
compose가 `DATABASE_URL`과 Redis 호스트를 컨테이너 이름(`db`, `redis`)으로 덮어쓰므로 `.env`는 그대로 두어도 됩니다.

```bash
./gradlew clean bootJar
docker compose -f docker-compose.dev.yml up -d --build
```

### 4. 확인

- 서버: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI 명세: `http://localhost:8080/v3/api-docs`

### 5. 테스트

테스트는 H2 인메모리 DB(`src/test/resources/application.properties`)를 사용합니다.

```bash
./gradlew test
```

### 관리자 계정 만들기

관리자 계정은 .env에 ADMIN_EMAIL과 ADMIN_PASSWORD를 기록하면 최초 관리자가 생성됩니다.
관리자로 임명된 회원은 다른 회원의 역할을 USER/ADMIN으로 변경하여 관리자로 지정할 수도 있고, 관리자 권한을 해제할 수도 있습니다.

역할 지정 변경은 다음과 같은 요청을 통해서 이루어집니다.

```
PATCH /api/admin/users/{userId}/role
```

```json
{ "role": "ADMIN" }
```


## 인증

Spring Security 폼 로그인 + 세션(`JSESSIONID` 쿠키) 방식입니다.

CSRF 보호가 적용되어 있어 `POST`, `PUT`, `PATCH`, `DELETE` 요청에는 `XSRF-TOKEN` 쿠키 값을 `X-XSRF-TOKEN` 헤더에 담아 보내야 합니다. (로그인, 회원가입 포함, 누락 시 거부)
`XSRF-TOKEN` 쿠키는 아무 `GET` 요청이나 보내면 발급되며, 로그인하면 값이 바뀌므로 요청할 때마다 쿠키에서 읽어야 합니다.

```bash
# CSRF 토큰 발급
curl -s -o /dev/null -c cookie.txt http://localhost:8080/login
TOKEN=$(awk '$6 == "XSRF-TOKEN" {print $7}' cookie.txt)

# 로그인 (username에 이메일을 넣습니다)
curl -i -b cookie.txt -c cookie.txt -X POST http://localhost:8080/login \
  -H "X-XSRF-TOKEN: $TOKEN" \
  -d "username=user@example.com" -d "password=password"

# 이후 조회 요청은 쿠키를 함께 보냅니다
curl -b cookie.txt -c cookie.txt http://localhost:8080/api/profile

# 변경 요청은 바뀐 CSRF 토큰을 다시 읽어 헤더에 담습니다
TOKEN=$(awk '$6 == "XSRF-TOKEN" {print $7}' cookie.txt)
curl -b cookie.txt -X POST http://localhost:8080/api/1/check \
  -H "X-XSRF-TOKEN: $TOKEN" -H "Content-Type: application/json" \
  -d '{ "code": "1234" }'
```

| 경로 | 접근 권한 |
| --- | --- |
| `POST /login`, `POST /api/signup`, Swagger 관련 경로 | 누구나 |
| `/api/admin/**` | `ADMIN` |
| 그 외 모든 경로 | 로그인한 사용자 |

## API

- 요청/응답 본문은 기본적으로 JSON입니다.
- 날짜는 `yyyy-MM-dd`, 시간은 `HH:mm:ss` 형식입니다.
- 출결 상태(`AttendStatus`): `PRESENT`(출석), `PERMITTED_ABSENT`(사유 결석), `NON_PERMITTED_ABSENT`(무단 결석)

### 회원 (User)

| Method | URL | 권한 | 설명 |
| --- | --- | --- | --- |
| POST | `/api/signup` | 누구나 | 회원가입 |
| GET | `/api/profile` | 로그인 | 내 프로필 조회 |
| PUT | `/api/profile` | 로그인 | 내 프로필 수정 |

<details>
<summary><code>POST /api/signup</code></summary>

```json
{
  "email": "user@example.com",
  "password": "password",
  "name": "홍길동",
  "department": "정보컴퓨터공학부",
  "studentId": "202412345",
  "generation": 5,
  "part": "BE",
  "team": "A"
}
```

응답: `200 OK` `"Signup Successful"`
</details>

<details>
<summary><code>GET /api/profile</code> · <code>PUT /api/profile</code></summary>

`PUT` 요청 본문

```json
{
  "studentId": "202412345",
  "name": "홍길동",
  "department": "정보컴퓨터공학부",
  "password": "password",
  "generation": 5,
  "part": "BE",
  "profilePhotoURL": "https://...",
  "team": "A"
}
```

응답 (`ProfileResponseDTO`)

```json
{
  "userId": 1,
  "name": "홍길동",
  "department": "정보컴퓨터공학부",
  "studentId": "202412345",
  "email": "user@example.com",
  "generation": 5,
  "part": "BE",
  "team": "A"
}
```
</details>

### 일정 (Schedule)

| Method | URL | 권한 | 설명 |
| --- | --- | --- | --- |
| GET | `/api/schedules` | 로그인 | 전체 일정 목록 |
| GET | `/api/schedule/{scheduleId}` | 로그인 | 일정 상세 |

<details>
<summary>응답 예시</summary>

`GET /api/schedules`

```json
[
  { "scheduleId": 1, "scheduleDate": "2026-03-02", "title": "정기 세션" }
]
```

`GET /api/schedule/{scheduleId}` (`ScheduleResponseDTO`)

```json
{
  "scheduleId": 1,
  "title": "정기 세션",
  "scheduleDate": "2026-03-02",
  "startTime": "19:00:00",
  "endTime": "21:00:00",
  "permissionPenalty": 1,
  "nonPermissionPenalty": 3
}
```
</details>

### 출석 (Attendance)

| Method | URL | 권한 | 설명 |
| --- | --- | --- | --- |
| POST | `/api/{scheduleId}/check` | 로그인 | 출석 코드로 출석 |
| POST | `/api/absent/reason` | 로그인 | 불참 사유 제출 (`PERMITTED_ABSENT`로 기록) |
| PATCH | `/api/absent/{absentId}/document` | 로그인 | 증빙 서류 업로드용 Presigned URL 발급 |
| GET | `/api/absent/{absentId}/document` | 로그인 | 증빙 서류 조회용 Presigned URL 발급 |
| GET | `/api/attendence` | 로그인 | 내 출결 목록 |

<details>
<summary><code>POST /api/{scheduleId}/check</code></summary>

```json
{ "code": "1234" }
```

응답 (문자열)

| 응답 | 의미 |
| --- | --- |
| `출석에 성공하였습니다` | 출석 처리 완료 |
| `제시된 코드와 다릅니다` | 코드 불일치 |
| `이미 만료된 코드입니다` | 발급 후 10분 경과 |
| `생성된 출석 코드가 없습니다` | 발급된 코드 없음 |
</details>

<details>
<summary><code>POST /api/absent/reason</code></summary>

```json
{ "scheduleId": 1, "reason": "시험 기간" }
```

응답: `"사유 제출 확인"`
</details>

<details>
<summary>증빙 서류 업로드 / 조회</summary>

1. `PATCH /api/absent/{absentId}/document`로 업로드 URL을 발급받습니다.

   ```json
   { "fileName": "proof.pdf", "contentType": "application/pdf" }
   ```

   ```json
   { "presignedURL": "https://...r2.cloudflarestorage.com/..." }
   ```

2. 발급받은 URL로 파일을 직접 업로드합니다. (유효 시간 1시간, `Content-Type`은 1번에서 보낸 값과 같아야 함)

   ```bash
   curl -X PUT -H "Content-Type: application/pdf" --data-binary @proof.pdf "<presignedURL>"
   ```

3. `GET /api/absent/{absentId}/document`로 다운로드 URL(`{ "presignedURL": "..." }`)을 받습니다.
</details>

<details>
<summary><code>GET /api/attendence</code></summary>

```json
[
  {
    "userId": 1,
    "userName": "홍길동",
    "scheduleDate": "2026-03-02",
    "title": "정기 세션",
    "attend": "PERMITTED_ABSENT",
    "reason": "시험 기간",
    "penalty": 1
  }
]
```

`penalty`는 일정에 설정된 `permissionPenalty`(사유 결석) / `nonPermissionPenalty`(무단 결석) 값이며, 출석은 `0`입니다.
</details>

### 관리자 - 출석 (Admin Attendance)

| Method | URL | 설명 |
| --- | --- | --- |
| GET | `/api/admin/create-code` | 출석 코드 발급 (4자리 숫자, 10분 유효, 새로 발급하면 이전 코드는 무효) |
| PATCH | `/api/admin/{attendId}` | 출결 상태 수정 |
| DELETE | `/api/admin/reset-attendence` | 출결 데이터 전체 초기화 |

<details>
<summary><code>PATCH /api/admin/{attendId}</code></summary>

```json
{
  "attend": "PERMITTED_ABSENT",
  "reason": "병결",
  "document": { "fileName": "proof.pdf", "contentType": "application/pdf" }
}
```

`document`를 보내면 응답에 업로드용 `presignedURL`이 포함됩니다. (생략 시 `null`)

```json
{
  "userId": 1,
  "userName": "홍길동",
  "scheduleDate": "2026-03-02",
  "title": "정기 세션",
  "attend": "PERMITTED_ABSENT",
  "reason": "병결",
  "penalty": 0,
  "presignedURL": "https://..."
}
```
</details>

### 관리자 - 일정 (Admin Schedule)

| Method | URL | 설명 |
| --- | --- | --- |
| POST | `/api/admin/schedule` | 일정 생성 (종료 시각에 자동 결석 처리 예약) |
| PUT | `/api/admin/{scheduleId}` | 일정 수정 (자동 결석 처리 시각 재등록) |
| DELETE | `/api/admin/{scheduleId}` | 일정 삭제 |
| GET | `/api/admin/{scheduleId}` | 일정별 출석자 / 미출석자 목록 |

<details>
<summary>요청 / 응답 예시</summary>

`POST /api/admin/schedule`, `PUT /api/admin/{scheduleId}` 요청 본문

```json
{
  "title": "정기 세션",
  "scheduleDate": "2026-03-02",
  "startTime": "19:00:00",
  "endTime": "21:00:00",
  "permissionPenalty": 1,
  "nonPermissionPenalty": 3
}
```

응답은 `ScheduleResponseDTO`([일정](#일정-schedule) 참고)입니다.

`GET /api/admin/{scheduleId}`

```json
{
  "attendees": [ { "userId": 1, "name": "홍길동" } ],
  "nonAttendees": [ { "userId": 2, "name": "김철수" } ]
}
```
</details>

### 관리자 - 회원 / 벌점 (Admin User)

| Method | URL | 설명 |
| --- | --- | --- |
| GET | `/api/admin/users` | 전체 회원 목록 |
| GET | `/api/admin/{userId}/attendencies` | 특정 회원의 출결 목록 |
| DELETE | `/api/admin/{userId}` | 회원 삭제 |
| GET | `/api/admin/penalties` | 전체 벌점 목록 |
| POST | `/api/admin/penalty` | 벌점 부여 |
| DELETE | `/api/admin/penalty/{penalty-id}` | 벌점 삭제 |

<details>
<summary>요청 / 응답 예시</summary>

`GET /api/admin/users`

```json
[
  {
    "userId": 1,
    "generation": 5,
    "name": "홍길동",
    "part": "BE",
    "department": "정보컴퓨터공학부",
    "studentId": "202412345",
    "profilePhotoURL": null
  }
]
```

`POST /api/admin/penalty` (`penaltyRuleId`는 `PenaltyRule` 테이블의 벌점 규정 ID)

```json
{ "userId": 1, "scheduleId": 1, "penaltyRuleId": 1 }
```

`GET /api/admin/penalties`

```json
[
  {
    "penaltyDate": "2026-03-02",
    "name": "홍길동",
    "penalties": [
      { "id": 1, "penalty": 3, "reason": "무단 결석", "notes": "" }
    ],
    "total": 3
  }
]
```
</details>

### 에러 응답

존재하지 않는 리소스를 조회하면 아래 형식으로 응답합니다.

```json
{ "error": "USER_NOT_FOUND", "status": 404, "message": "존재하지 않는 사용자입니다" }
```

| error | message |
| --- | --- |
| `USER_NOT_FOUND` | 존재하지 않는 사용자입니다 |
| `SCHEDULE_NOT_FOUND` | 일정을 찾을 수 없습니다 |
| `ATTENDENCE_NOT_FOUND` | 출석 데이터가 존재하지 않습니다 |
| `PENALTY_NOT_FOUND` | 벌점 부여 목록을 찾을 수 없습니다 |
| `PENALTY_RULE_NOT_FOUND` | 벌점 부여 규정을 찾을 수 없습니다 |

## 프로젝트 구조

```
src/main/java/apptive/attendence
├── config        # Cloudflare R2(S3) 클라이언트 설정
├── controller    # REST 컨트롤러 (일반 / admin)
├── dto           # request, response, service DTO
├── entity        # JPA 엔티티, Redis 엔티티(Code), enum
├── exception     # 커스텀 예외와 전역 예외 처리
├── repository    # JPA / Redis Repository
├── scheduler     # 일정 종료 시 자동 결석 처리
├── security      # Spring Security 설정, UserDetailsService
└── service       # 비즈니스 로직
```
