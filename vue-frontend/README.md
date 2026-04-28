# MSA Demo Vue Frontend

Vue 3 + Vite frontend for the MSA demo backend.

## Run

Start backend services first:

1. `backend/eureka-server`
2. `backend/member-service`
3. `backend/board-service`
4. `backend/api-gateway`

Then run the frontend:

```bash
npm install
npm run dev
```

Open:

```text
http://localhost:5173
```

The Vite dev server proxies `/api` requests to `http://localhost:8000`.
