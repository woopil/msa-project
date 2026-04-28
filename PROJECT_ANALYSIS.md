# MSA 게시판 프로젝트 분석

## 1. 프로젝트 개요

이 프로젝트는 Spring Boot 기반 MSA 백엔드와 Vue 기반 프론트엔드로 구성된 게시판/회원 관리 시스템이다.

주요 기능은 다음과 같다.

- 회원가입, 로그인, JWT access/refresh token 발급
- 게시글 등록, 조회, 검색, 수정, 삭제
- 관리자 회원 관리
- 회원 권한 관리: 관리자, 담당자, 사용자
- 회원 상태 관리: 정상, 정지, 삭제
- 회원 상태 변경 이력 관리: 정지, 해제, 삭제, 복구
- API Gateway 기반 JWT 인증 및 서비스 라우팅
- Eureka 기반 서비스 디스커버리
- Feign + Resilience4j 기반 서비스 간 통신 장애 대응

## 2. 전체 구조

```text
msa-project
├── backend
│   ├── api-gateway
│   ├── board-service
│   ├── eureka-server
│   └── member-service
├── vue-frontend
├── logs
├── API_SCENARIO.md
├── RUNNING.md
└── PROJECT_ANALYSIS.md
```

## 3. 기술 스택

### Backend

- Java 17
- Spring Boot 4.0.5
- Spring Cloud 2025.1.1
- Spring Web MVC
- Spring Cloud Gateway WebFlux
- Spring Data JPA
- Spring Security PasswordEncoder
- Spring Data Redis
- Spring Cloud OpenFeign
- Resilience4j Circuit Breaker
- Eureka Client/Server
- PostgreSQL
- JWT: `io.jsonwebtoken:jjwt`
- Lombok
- Gradle 멀티 모듈

### Frontend

- Vue 3
- Vue Router
- Vite
- Fetch API 기반 API 클라이언트
- LocalStorage 기반 세션 저장

## 4. 백엔드 모듈 구성

### 4.1 eureka-server

서비스 디스커버리 서버다.

- 기본 포트: `8761`
- 각 서비스가 Eureka에 등록된다.
- Gateway와 서비스 간 라우팅은 `lb://service-name` 방식으로 처리된다.

주요 설정:

```yaml
spring.application.name: eureka-server
server.port: 8761
eureka.client.register-with-eureka: false
eureka.client.fetch-registry: false
```

### 4.2 api-gateway

외부 요청의 단일 진입점이다.

- 기본 포트: `8000`
- `/api/boards/**` → `board-service`
- `/api/members/**` → `member-service`
- JWT 검증 후 내부 서비스로 사용자 정보를 헤더로 전달한다.

전달 헤더:

- `X-User-Id`
- `X-Login-Id`
- `X-User-Role`

공개 API:

- `/api/members/login`
- `/api/members/signup`
- `/api/members/refresh`

인증 실패 응답은 JSON 포맷으로 반환된다.

```json
{
  "code": "TOKEN_EXPIRED",
  "message": "토큰이 만료되었습니다.",
  "timestamp": "...",
  "errors": null
}
```

### 4.3 member-service

회원, 인증, 관리자 회원 관리 기능을 담당한다.

기본 포트:

- `8081`

주요 책임:

- 회원가입
- 로그인
- access token / refresh token 재발급
- 로그아웃
- 회원 단건/다건 조회
- 관리자 회원 조회
- 권한 변경
- 회원 정지/해제
- 회원 삭제/복구
- 회원 상태 변경 이력 조회

### 4.4 board-service

게시글 도메인을 담당한다.

기본 포트:

- `8082`

주요 책임:

- 게시글 등록
- 게시글 목록 조회
- 게시글 검색
- 내 게시글 조회
- 작성자별 게시글 조회
- 게시글 수정
- 게시글 soft delete
- 작성자 이름 조회를 위한 member-service 연동

## 5. 프론트엔드 구조

```text
vue-frontend/src
├── api
│   ├── boardApi.js
│   ├── httpClient.js
│   ├── memberApi.js
│   ├── roleUtils.js
│   └── sessionStorage.js
├── components
│   ├── board
│   ├── feedback
│   ├── layout
│   └── member
├── pages
│   ├── BoardPage.vue
│   ├── LoginPage.vue
│   ├── MembersPage.vue
│   └── NotFoundPage.vue
└── router
    └── index.js
```

라우팅:

- `/login`: 로그인/회원가입
- `/boards`: 게시판 콘솔
- `/members`: 회원 관리 화면, 관리자만 접근
- `/`: 로그인 여부에 따라 `/boards` 또는 `/login`으로 이동

Vite 개발 서버는 `/api` 요청을 `http://localhost:8000` API Gateway로 프록시한다.

## 6. 인증 및 권한 흐름

### 6.1 로그인

1. 사용자가 로그인 요청
2. `member-service`가 loginId를 trim + lowercase 처리
3. 회원 존재 여부, 삭제 상태, 비밀번호, 정지 상태 확인
4. access token과 refresh token 발급
5. refresh token은 Redis에 저장
6. 프론트는 토큰과 사용자 정보를 localStorage에 저장

### 6.2 API 요청

1. 프론트가 `Authorization: Bearer <accessToken>` 헤더 전송
2. Gateway가 JWT 검증
3. Gateway가 내부 헤더를 추가
4. 서비스는 `X-User-Id`, `X-User-Role` 기반으로 권한 판단

### 6.3 토큰 재발급

1. access token 만료 시 프론트 `httpClient`가 refresh API 호출
2. `member-service`가 refresh token 검증
3. Redis 저장 토큰과 일치하는지 확인
4. 회원이 삭제/정지 상태면 refresh token 삭제 후 실패 처리
5. 정상 상태면 새 access/refresh token 발급

## 7. 회원 도메인 분석

### 7.1 테이블 분리

회원 정보는 `members`와 `member_profile`로 분리되어 있다.

`members`:

- id
- loginId
- password
- role
- status
- suspendedAt
- suspensionReason
- deletedAt
- createdAt
- updatedAt

`member_profile`:

- id
- member_id
- name
- email
- createdAt
- updatedAt

`member_profile.member_id`는 `members.id`를 참조하는 1:1 구조다.

### 7.2 권한

현재 권한은 3단계다.

- `ADMIN`: 관리자
- `MANAGER`: 담당자
- `USER`: 사용자

관리자 기능은 현재 `ADMIN`만 가능하다.

### 7.3 회원 상태

회원 상태는 다음 3가지다.

- `ACTIVE`: 정상
- `SUSPENDED`: 정지
- `DELETED`: 삭제

삭제는 물리 삭제가 아니라 soft delete다.

### 7.4 회원 상태 변경 이력

회원 상태 변경 이력은 `member_status_history`에서 통합 관리한다.

이력 액션:

- `SUSPEND`: 정지
- `RELEASE`: 정지 해제
- `DELETE`: 삭제
- `RESTORE`: 복구

주요 컬럼:

- id
- member_id
- action
- reason
- actorMemberId
- createdAt

조회 응답에는 처리자 이름 `actorName`도 포함된다.

## 8. 게시판 도메인 분석

### 8.1 게시글 엔티티

`boards` 테이블 주요 컬럼:

- id
- title
- content
- writerId
- status
- deletedAt
- createdAt
- updatedAt

게시글 삭제도 soft delete 방식이다.

### 8.2 게시글 조회

게시글 목록은 삭제되지 않은 게시글만 조회한다.

검색 대상:

- 제목
- 내용

정렬 가능 컬럼:

- id
- title
- createdAt
- updatedAt

현재 프론트에서는 `updatedAt` 기준 최신순/오래된순 선택 흐름을 사용한다.

### 8.3 작성자 정보 조회

게시글 응답에는 작성자 이름이 포함된다.

`board-service`는 `member-service`를 Feign Client로 호출한다.

- 단건 게시글: `/members/{id}`
- 목록 게시글: `/members?ids=...`

member-service 장애 시 fallback으로 `알 수 없는 작성자`를 반환한다.

## 9. 관리자 회원 관리 화면

회원 관리 화면은 `/members` 경로이며 관리자만 접근 가능하다.

탭 구성:

- 정상 회원
- 정지 회원
- 삭제 회원

주요 기능:

- 회원 검색
- 권한 변경
- 회원 정지
- 회원 정지 해제
- 회원 삭제
- 삭제 회원 복구
- 상태 변경 이력 조회

화면 정책:

- 본인 계정은 정지/삭제/권한 변경 불가
- 삭제 회원은 권한 변경 불가
- 정지 회원은 권한 변경 불가
- 정지/삭제/복구 처리 후 목록 자동 새로고침
- 상태 변경 이력 모달에서 처리자 이름 표시

## 10. 에러 응답

각 서비스는 `GlobalExceptionHandler`와 `ErrorResponse`를 통해 에러 응답 포맷을 맞추고 있다.

공통 형태:

```json
{
  "code": "ERROR_CODE",
  "message": "사용자 메시지",
  "timestamp": "...",
  "errors": null
}
```

Gateway 인증 실패도 유사한 JSON 형태로 반환한다.

## 11. 설정 및 Profile

각 백엔드 서비스는 profile을 분리한다.

- `application.yaml`
- `application-dev.yaml`
- `application-prod.yaml`

공통 설정은 `application.yaml`에 두고, DB/Redis/Eureka/JWT 등 환경별 값은 dev/prod로 분리한다.

현재 dev 기본 profile:

```yaml
spring.profiles.default: dev
```

member-service dev JPA 설정은 기본적으로 `create-drop`이다.

운영 profile은 `validate`를 사용한다.

## 12. 로그 구조

서비스별 로그 파일이 분리되어 있다.

- `logs/api-gateway.log`
- `logs/eureka-server.log`
- `logs/member-service.log`
- `logs/board-service.log`

rolling policy:

- 파일 크기: 10MB
- 보관 기간: 14일
- 전체 용량: 1GB

SQL 로그도 별도 파일로 분리된 설정이 포함되어 있다.

## 13. 주요 API 요약

### Member API

| Method | Path | 설명 |
|---|---|---|
| POST | `/members/signup` | 회원가입 |
| POST | `/members/login` | 로그인 |
| POST | `/members/refresh` | 토큰 재발급 |
| POST | `/members/logout` | 로그아웃 |
| GET | `/members/{id}` | 회원 단건 조회 |
| GET | `/members?ids=...` | 회원 다건 조회 |
| GET | `/members/admin` | 관리자 회원 목록 조회 |
| PATCH | `/members/admin/{id}/role` | 회원 권한 변경 |
| PATCH | `/members/admin/{id}/suspension` | 회원 정지/해제 |
| GET | `/members/admin/{id}/status-history` | 회원 상태 변경 이력 조회 |
| DELETE | `/members/admin/{id}` | 회원 삭제 처리 |
| PATCH | `/members/admin/{id}/restore` | 삭제 회원 복구 |

### Board API

| Method | Path | 설명 |
|---|---|---|
| GET | `/boards` | 게시글 목록 조회 |
| GET | `/boards/{id}` | 게시글 단건 조회 |
| POST | `/boards` | 게시글 등록 |
| PUT | `/boards/{id}` | 게시글 수정 |
| DELETE | `/boards/{id}` | 게시글 삭제 |
| GET | `/boards/me` | 내 게시글 조회 |
| GET | `/boards/writer/{writerId}` | 작성자별 게시글 조회 |

Gateway를 통과할 때는 `/api` prefix가 붙는다.

예:

- `/api/members/login`
- `/api/boards`

## 14. 실행 순서

권장 실행 순서:

1. PostgreSQL 실행
2. Redis 실행
3. Eureka Server 실행
4. Member Service 실행
5. Board Service 실행
6. API Gateway 실행
7. Vue Frontend 실행

프론트 개발 서버:

```bash
npm run dev
```

프론트 빌드:

```bash
npm run build
```

백엔드 전체 빌드:

```bash
./gradlew build
```

특정 서비스 테스트:

```bash
./gradlew :member-service:test
./gradlew :board-service:test
```

## 15. 현재 설계의 장점

- Gateway에서 JWT 검증을 집중 처리한다.
- 서비스 내부는 Gateway가 전달한 사용자 헤더를 기준으로 권한을 판단한다.
- 회원 상태가 `ACTIVE`, `SUSPENDED`, `DELETED`로 명확히 분리되어 있다.
- 회원 삭제와 게시글 삭제가 soft delete로 처리되어 복구 가능성이 있다.
- 게시글 목록에서 작성자 조회를 batch API로 처리해 N+1 호출을 줄였다.
- Feign fallback이 있어 member-service 장애 시 게시글 화면이 완전히 깨지지 않는다.
- dev/prod profile이 분리되어 운영 설정으로 확장하기 쉽다.
- 서비스별 로그 파일이 분리되어 장애 분석이 쉽다.

## 16. 리스크 및 개선 포인트

### 16.1 운영 DB 마이그레이션 필요

dev는 `create-drop`이지만 prod는 `validate`다.

운영 반영 전에는 다음 테이블/컬럼에 대한 마이그레이션이 필요하다.

- `members`
- `member_profile`
- `member_status_history`
- `boards`
- soft delete 관련 컬럼
- 상태/권한 enum 컬럼

Flyway 또는 Liquibase 도입을 권장한다.

### 16.2 Role 타입 중복

member-service에는 `Role`, board-service에는 `RoleType`이 따로 있다.

현재 값은 동일하지만 장기적으로는 공통 계약이 어긋날 수 있다.

개선 방향:

- 공통 enum 모듈 도입
- 또는 Gateway/JWT claim의 role 문자열 계약을 명시한 문서화
- 각 서비스에서 동일한 role parser 정책 유지

### 16.3 서비스 간 인증 신뢰 경계

각 서비스는 Gateway가 전달한 `X-User-*` 헤더를 신뢰한다.

운영에서는 내부 서비스 직접 접근을 막아야 한다.

개선 방향:

- 내부망 접근 제한
- Gateway only ingress 구성
- 서비스 간 mTLS 또는 내부 인증 헤더 검토

### 16.4 refresh token 저장소 장애 대응

refresh token은 Redis에 저장된다.

Redis 장애 시 로그인 유지/재발급에 직접 영향이 있다.

개선 방향:

- Redis health check
- 장애 시 명확한 에러 응답
- 운영 Redis persistence/replica 구성

### 16.5 테스트 보강 필요

현재 컴파일 검증은 되지만 실제 도메인 테스트가 부족하다.

우선순위 높은 테스트:

- 로그인 실패 케이스
- 정지/삭제 회원 refresh 차단
- 관리자 권한 변경
- 정지 회원 권한 변경 차단
- 회원 삭제/복구 이력 저장
- 게시글 삭제 권한: 작성자/관리자/일반 사용자
- Feign fallback 동작

### 16.6 관리자 기능 권한 정책 세분화

현재 관리자 기능은 `ADMIN`만 가능하다.

`MANAGER` 권한이 도입되어 있으나 실제 정책은 아직 제한적이다.

검토할 정책:

- 담당자는 회원 조회만 가능
- 담당자는 게시글 관리 가능
- 담당자는 회원 정지 가능하지만 삭제 불가
- 담당자는 권한 변경 불가

## 17. 추천 다음 작업

1. DB 마이그레이션 도입
   - `create-drop` 의존을 줄이고 운영 반영 가능한 스키마 관리로 전환

2. Role 계약 정리
   - `Role`과 `RoleType` 중복 제거 또는 명시적 계약 문서화

3. 통합 테스트 추가
   - 회원 상태 변경, 게시글 삭제 권한, 토큰 재발급 흐름 우선

4. 관리자 권한 정책 세분화
   - `ADMIN`, `MANAGER`, `USER`의 실제 기능 범위 확정

5. API 문서 자동화
   - Spring REST Docs 또는 OpenAPI 도입 검토

6. 프론트 상태 관리 정리
   - 현재 localStorage + reactive 흐름을 composable 형태로 분리 가능

7. 운영 보안 강화
   - Gateway 우회 차단, 내부 서비스 접근 제한, JWT secret 관리 강화
