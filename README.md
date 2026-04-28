# MSA Board Project

Spring Boot MSA backend and Vue frontend based board and member management project.

## Overview

- Member signup and login
- JWT access/refresh token handling
- Board post create, read, update, delete, and search
- Admin member management
- Role and status management
- API Gateway based routing and authentication
- Eureka based service discovery

## Project Structure

```text
msa-project
├── backend
│   ├── api-gateway
│   ├── board-service
│   ├── eureka-server
│   └── member-service
├── vue-frontend
├── API_SCENARIO.md
├── PROJECT_ANALYSIS.md
└── RUNNING.md
```

## Tech Stack

### Backend

- Java 17
- Spring Boot
- Spring Cloud Gateway
- Eureka
- Spring Data JPA
- Redis
- PostgreSQL
- Gradle Multi Module

### Frontend

- Vue 3
- Vue Router
- Vite

## Services

- `eureka-server`: service discovery
- `api-gateway`: API gateway and routing
- `member-service`: member/auth management
- `board-service`: board management
- `vue-frontend`: user interface

## How To Run

See [RUNNING.md](C:/workspace/msa-project/RUNNING.md) for detailed commands.

### Backend

Run each service in a separate terminal.

```powershell
cd C:\workspace\msa-project\backend\eureka-server
.\gradlew.bat bootRun
```

```powershell
cd C:\workspace\msa-project\backend\member-service
.\gradlew.bat bootRun
```

```powershell
cd C:\workspace\msa-project\backend\board-service
.\gradlew.bat bootRun
```

```powershell
cd C:\workspace\msa-project\backend\api-gateway
.\gradlew.bat bootRun
```

### Frontend

```powershell
cd C:\workspace\msa-project\vue-frontend
npm install
npm run dev
```

## Default URLs

- Eureka: `http://localhost:8761`
- Gateway: `http://localhost:8000`
- Frontend: `http://localhost:5173`

## Documents

- [RUNNING.md](C:/workspace/msa-project/RUNNING.md)
- [API_SCENARIO.md](C:/workspace/msa-project/API_SCENARIO.md)
- [PROJECT_ANALYSIS.md](C:/workspace/msa-project/PROJECT_ANALYSIS.md)
- [ROLE_POLICY.md](C:/workspace/msa-project/ROLE_POLICY.md)
