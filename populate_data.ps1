# Script to populate sample transaction data across all modes
Write-Host "Resetting all databases..." -ForegroundColor Cyan
Invoke-RestMethod -Uri "http://localhost:8080/api/reset" -Method Post | Out-Null

Start-Sleep -Seconds 1

# 1. Seata TCC - Success
Write-Host "Executing Seata TCC (Success)..." -ForegroundColor Green
Invoke-RestMethod -Uri "http://localhost:8080/api/transfer/tcc" -Method Post -ContentType "application/json" -Body '{"senderId":1,"receiverId":2,"amount":10000,"simulateFailure":false}' | Out-Null

# 2. Seata TCC - Failure (Rollback)
Write-Host "Executing Seata TCC (Failure/Cancel)..." -ForegroundColor Yellow
try {
    Invoke-RestMethod -Uri "http://localhost:8080/api/transfer/tcc" -Method Post -ContentType "application/json" -Body '{"senderId":1,"receiverId":2,"amount":15000,"simulateFailure":true}' | Out-Null
} catch {}

# 3. Seata AT - Success
Write-Host "Executing Seata AT (Success)..." -ForegroundColor Green
Invoke-RestMethod -Uri "http://localhost:8080/api/transfer/at" -Method Post -ContentType "application/json" -Body '{"senderId":1,"receiverId":2,"amount":20000,"simulateFailure":false}' | Out-Null

# 4. Seata AT - Failure (Rollback)
Write-Host "Executing Seata AT (Failure/Rollback)..." -ForegroundColor Yellow
try {
    Invoke-RestMethod -Uri "http://localhost:8080/api/transfer/at" -Method Post -ContentType "application/json" -Body '{"senderId":1,"receiverId":2,"amount":25000,"simulateFailure":true}' | Out-Null
} catch {}

# 5. Saga Orchestration - Success
Write-Host "Executing Saga Orchestration (Success)..." -ForegroundColor Green
Invoke-RestMethod -Uri "http://localhost:8080/api/transfer/saga" -Method Post -ContentType "application/json" -Body '{"senderId":1,"receiverId":2,"amount":30000,"simulateFailure":false}' | Out-Null

# 6. Saga Orchestration - Failure (Compensation)
Write-Host "Executing Saga Orchestration (Failure/Compensation)..." -ForegroundColor Yellow
try {
    Invoke-RestMethod -Uri "http://localhost:8080/api/transfer/saga" -Method Post -ContentType "application/json" -Body '{"senderId":1,"receiverId":2,"amount":35000,"simulateFailure":true}' | Out-Null
} catch {}

# 7. Saga Choreography (Kafka) - Success
Write-Host "Executing Saga Choreography (Success)..." -ForegroundColor Green
Invoke-RestMethod -Uri "http://localhost:8080/api/transfer/saga-kafka" -Method Post -ContentType "application/json" -Body '{"senderId":1,"receiverId":2,"amount":40000,"simulateFailure":false}' | Out-Null

# 8. Saga Choreography (Kafka) - Failure (Compensation)
Write-Host "Executing Saga Choreography (Failure/Compensation)..." -ForegroundColor Yellow
try {
    Invoke-RestMethod -Uri "http://localhost:8080/api/transfer/saga-kafka" -Method Post -ContentType "application/json" -Body '{"senderId":1,"receiverId":2,"amount":45000,"simulateFailure":true}' | Out-Null
} catch {}

Write-Host "`nSample data generation completed!" -ForegroundColor Green
Write-Host "Open Dashboard: http://localhost:8080 to view the generated logs." -ForegroundColor Yellow
