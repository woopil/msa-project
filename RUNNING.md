# Running Services

## Start Backend

Run each command in a separate terminal.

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

## Start Frontend

```powershell
cd C:\workspace\msa-project\vue-frontend
npm install
npm run dev
```

## Stop Services By Port

```powershell
$ports = @(8761, 8081, 8082, 8000, 5173)
foreach ($port in $ports) {
    $connections = netstat -ano | Select-String ":$port\s"
    foreach ($connection in $connections) {
        $parts = ($connection.Line -split '\s+') | Where-Object { $_ }
        if ($parts[3] -eq 'LISTENING') {
            Stop-Process -Id ([int]$parts[4]) -Force
        }
    }
}
```

## Useful URLs

```text
Eureka:   http://localhost:8761
Gateway:  http://localhost:8000
Frontend: http://localhost:5173
```
