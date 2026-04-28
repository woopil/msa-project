# MSA Demo API Call Scenario

이 문서는 `curl` 또는 Postman으로 API를 호출하는 기본 시나리오를 정리합니다.
모든 외부 요청은 API Gateway(`http://localhost:8000`)를 기준으로 호출합니다.

## 1. Prerequisites

서비스 실행 순서:

1. Redis 실행: `localhost:6379`
2. PostgreSQL 실행: `localhost:5432`
   - database: `boarddb`
   - username: `admin`
   - password: `1234`
3. Eureka Server 실행: `eureka-server`, port `8761`
4. Member Service 실행: `member-service`, port `8081`
5. Board Service 실행: `board-service`, port `8082`
6. API Gateway 실행: `api-gateway`, port `8000`

Eureka 대시보드:

```text
http://localhost:8761
```

Gateway base URL:

```text
http://localhost:8000
```

## 2. Routing

Gateway는 외부 요청을 아래처럼 내부 서비스로 라우팅합니다.

| External URL | Internal Service | Internal Path |
| --- | --- | --- |
| `/api/members/**` | `member-service` | `/members/**` |
| `/api/boards/**` | `board-service` | `/boards/**` |

로그인, 회원가입, 토큰 재발급은 JWT 없이 호출할 수 있습니다.
그 외 API는 `Authorization: Bearer {accessToken}` 헤더가 필요합니다.

## 3. Postman Environment

Postman Environment에 아래 변수를 만들어두면 편합니다.

| Variable | Initial Value |
| --- | --- |
| `baseUrl` | `http://localhost:8000` |
| `accessToken` | empty |
| `refreshToken` | empty |
| `memberId` | empty |
| `boardId` | empty |

로그인 요청의 `Tests` 탭에 아래 스크립트를 넣으면 토큰이 자동 저장됩니다.

```javascript
const body = pm.response.json();

pm.environment.set("accessToken", body.accessToken);
pm.environment.set("refreshToken", body.refreshToken);
```

토큰 재발급 요청의 `Tests` 탭에도 같은 스크립트를 사용할 수 있습니다.

인증이 필요한 요청에는 아래 Header를 추가합니다.

```text
Authorization: Bearer {{accessToken}}
Content-Type: application/json
```

## 4. Member Scenario

### 4.1 Signup

```bash
curl -X POST "http://localhost:8000/api/members/signup" ^
  -H "Content-Type: application/json" ^
  -d "{\"loginId\":\"user1\",\"password\":\"password1234\",\"name\":\"User One\",\"email\":\"user1@example.com\"}"
```

Expected response:

```json
{
  "id": 1,
  "loginId": "user1",
  "name": "User One",
  "email": "user1@example.com",
  "role": "USER"
}
```

Postman:

```text
POST {{baseUrl}}/api/members/signup
```

Body:

```json
{
  "loginId": "user1",
  "password": "password1234",
  "name": "User One",
  "email": "user1@example.com"
}
```

### 4.2 Login

```bash
curl -X POST "http://localhost:8000/api/members/login" ^
  -H "Content-Type: application/json" ^
  -d "{\"loginId\":\"user1\",\"password\":\"password1234\"}"
```

Expected response:

```json
{
  "accessToken": "...",
  "refreshToken": "..."
}
```

Postman:

```text
POST {{baseUrl}}/api/members/login
```

Body:

```json
{
  "loginId": "user1",
  "password": "password1234"
}
```

### 4.3 Get Member

```bash
curl -X GET "http://localhost:8000/api/members/1" ^
  -H "Authorization: Bearer ACCESS_TOKEN"
```

Postman:

```text
GET {{baseUrl}}/api/members/{{memberId}}
```

Headers:

```text
Authorization: Bearer {{accessToken}}
```

### 4.4 Get Members By IDs

이 API는 게시글 목록에서 작성자 정보를 한 번에 가져오기 위해 사용합니다.

```bash
curl -X GET "http://localhost:8000/api/members?ids=1&ids=2" ^
  -H "Authorization: Bearer ACCESS_TOKEN"
```

Expected response:

```json
[
  {
    "id": 1,
    "loginId": "user1",
    "name": "User One",
    "email": "user1@example.com",
    "role": "USER"
  },
  {
    "id": 2,
    "loginId": "user2",
    "name": "User Two",
    "email": "user2@example.com",
    "role": "USER"
  }
]
```

Postman:

```text
GET {{baseUrl}}/api/members?ids=1&ids=2
```

### 4.5 Refresh Token

```bash
curl -X POST "http://localhost:8000/api/members/refresh" ^
  -H "Content-Type: application/json" ^
  -d "{\"refreshToken\":\"REFRESH_TOKEN\"}"
```

Expected response:

```json
{
  "accessToken": "...",
  "refreshToken": "..."
}
```

Postman:

```text
POST {{baseUrl}}/api/members/refresh
```

Body:

```json
{
  "refreshToken": "{{refreshToken}}"
}
```

### 4.6 Logout

```bash
curl -X POST "http://localhost:8000/api/members/logout" ^
  -H "Authorization: Bearer ACCESS_TOKEN"
```

Expected response:

```text
로그아웃 완료
```

Postman:

```text
POST {{baseUrl}}/api/members/logout
```

Headers:

```text
Authorization: Bearer {{accessToken}}
```

## 5. Board Scenario

### 5.1 Create Board

```bash
curl -X POST "http://localhost:8000/api/boards" ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer ACCESS_TOKEN" ^
  -d "{\"title\":\"First board\",\"content\":\"Hello board service\"}"
```

Expected response:

```json
{
  "id": 1,
  "title": "First board",
  "content": "Hello board service",
  "writerId": 1,
  "writerName": "User One",
  "createdAt": "2026-04-20T14:00:00",
  "updatedAt": "2026-04-20T14:00:00"
}
```

Postman:

```text
POST {{baseUrl}}/api/boards
```

Headers:

```text
Authorization: Bearer {{accessToken}}
Content-Type: application/json
```

Body:

```json
{
  "title": "First board",
  "content": "Hello board service"
}
```

### 5.2 Get Board

```bash
curl -X GET "http://localhost:8000/api/boards/1" ^
  -H "Authorization: Bearer ACCESS_TOKEN"
```

Postman:

```text
GET {{baseUrl}}/api/boards/{{boardId}}
```

### 5.3 Get Board List

```bash
curl -X GET "http://localhost:8000/api/boards?page=0&size=10&sortBy=id&direction=desc" ^
  -H "Authorization: Bearer ACCESS_TOKEN"
```

Search example:

```bash
curl -X GET "http://localhost:8000/api/boards?page=0&size=10&keyword=hello&sortBy=createdAt&direction=desc" ^
  -H "Authorization: Bearer ACCESS_TOKEN"
```

Postman:

```text
GET {{baseUrl}}/api/boards?page=0&size=10&sortBy=id&direction=desc
```

Supported sort fields:

```text
id, title, createdAt, updatedAt
```

Supported direction values:

```text
asc, desc
```

### 5.4 Get My Boards

```bash
curl -X GET "http://localhost:8000/api/boards/me?page=0&size=10" ^
  -H "Authorization: Bearer ACCESS_TOKEN"
```

Postman:

```text
GET {{baseUrl}}/api/boards/me?page=0&size=10
```

### 5.5 Get Boards By Writer

```bash
curl -X GET "http://localhost:8000/api/boards/writer/1?page=0&size=10" ^
  -H "Authorization: Bearer ACCESS_TOKEN"
```

Postman:

```text
GET {{baseUrl}}/api/boards/writer/{{memberId}}?page=0&size=10
```

### 5.6 Update Board

```bash
curl -X PUT "http://localhost:8000/api/boards/1" ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer ACCESS_TOKEN" ^
  -d "{\"title\":\"Updated board\",\"content\":\"Updated content\"}"
```

Postman:

```text
PUT {{baseUrl}}/api/boards/{{boardId}}
```

Body:

```json
{
  "title": "Updated board",
  "content": "Updated content"
}
```

Only the writer can update a board.

### 5.7 Delete Board

```bash
curl -X DELETE "http://localhost:8000/api/boards/1" ^
  -H "Authorization: Bearer ACCESS_TOKEN"
```

Expected response:

```text
삭제 완료
```

Only the writer or an `ADMIN` user can delete a board.

## 6. Error Examples

### 6.1 Missing Authorization Header

Request:

```bash
curl -X GET "http://localhost:8000/api/boards"
```

Expected response:

```json
{
  "code": "AUTH_HEADER_MISSING",
  "message": "Authorization 헤더가 없습니다.",
  "timestamp": "...",
  "errors": null
}
```

### 6.2 Invalid Token

Request:

```bash
curl -X GET "http://localhost:8000/api/boards" ^
  -H "Authorization: Bearer invalid-token"
```

Expected response:

```json
{
  "code": "INVALID_TOKEN",
  "message": "유효하지 않은 토큰입니다.",
  "timestamp": "...",
  "errors": null
}
```

### 6.3 Validation Error

Request:

```bash
curl -X POST "http://localhost:8000/api/boards" ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer ACCESS_TOKEN" ^
  -d "{\"title\":\"\",\"content\":\"\"}"
```

Expected response:

```json
{
  "code": "VALIDATION_ERROR",
  "message": "입력값이 올바르지 않습니다.",
  "timestamp": "...",
  "errors": {
    "title": "제목은 필수입니다.",
    "content": "내용은 필수입니다."
  }
}
```

## 7. Notes

- `member-service`의 회원 저장소는 현재 인메모리입니다. 서버를 재시작하면 가입한 회원 정보가 사라집니다.
- `refreshToken`은 Redis에 저장됩니다. Redis가 실행 중이어야 로그인과 토큰 재발급 흐름이 정상 동작합니다.
- `board-service`는 PostgreSQL을 사용합니다. PostgreSQL이 실행 중이고 `boarddb` 데이터베이스가 있어야 합니다.
- Gateway가 JWT를 검증하고 내부 서비스에는 `X-User-Id`, `X-Login-Id`, `X-User-Role` 헤더를 전달합니다.
