# Startup Script for Digital Wallet System
# Starts all 8 services in correct order with proper delays

$MVN = "C:\Users\dhanu\apache-maven-3.9.9\bin\mvn.cmd"
$BASE = "C:\Users\dhanu\Documents\SOA-Project"

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  Fault-Tolerant Digital Wallet & Ledger System Startup" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host ""

# Step 1: Build all services
Write-Host "[1/2] Building all modules (skipping tests for fast startup)..." -ForegroundColor Yellow
& $MVN clean install -DskipTests -q
if ($LASTEXITCODE -ne 0) { Write-Host "BUILD FAILED! Check errors above." -ForegroundColor Red; exit 1 }
Write-Host "  Build successful!" -ForegroundColor Green
Write-Host ""

# Step 2: Start services
Write-Host "[2/2] Starting microservices..." -ForegroundColor Yellow
Write-Host ""

Write-Host "  [1/8] Starting Service Registry (Eureka)..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$BASE\service-registry'; Write-Host 'SERVICE REGISTRY STARTING...' -ForegroundColor Green; & '$MVN' spring-boot:run"
Write-Host "       Waiting 20 seconds for Eureka to initialize..."
Start-Sleep -Seconds 20

Write-Host "  [2/8] Starting API Gateway..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$BASE\api-gateway'; Write-Host 'API GATEWAY STARTING...' -ForegroundColor Green; & '$MVN' spring-boot:run"
Start-Sleep -Seconds 10

Write-Host "  [3/8] Starting Auth Service..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$BASE\auth-service'; Write-Host 'AUTH SERVICE STARTING...' -ForegroundColor Green; & '$MVN' spring-boot:run"
Start-Sleep -Seconds 10

Write-Host "  [4/8] Starting User Service..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$BASE\user-service'; Write-Host 'USER SERVICE STARTING...' -ForegroundColor Green; & '$MVN' spring-boot:run"
Start-Sleep -Seconds 5

Write-Host "  [5/8] Starting Wallet Service..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$BASE\wallet-service'; Write-Host 'WALLET SERVICE STARTING...' -ForegroundColor Green; & '$MVN' spring-boot:run"
Start-Sleep -Seconds 5

Write-Host "  [6/8] Starting Transaction Service..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$BASE\transaction-service'; Write-Host 'TRANSACTION SERVICE STARTING...' -ForegroundColor Green; & '$MVN' spring-boot:run"
Start-Sleep -Seconds 5

Write-Host "  [7/8] Starting Ledger Service..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$BASE\ledger-service'; Write-Host 'LEDGER SERVICE STARTING...' -ForegroundColor Green; & '$MVN' spring-boot:run"
Start-Sleep -Seconds 5

Write-Host "  [8/8] Starting Notification Service..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$BASE\notification-service'; Write-Host 'NOTIFICATION SERVICE STARTING...' -ForegroundColor Green; & '$MVN' spring-boot:run"
Start-Sleep -Seconds 5

Write-Host "  [Frontend] Starting React + Vite UI..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "$env:Path = 'C:\Program Files\nodejs;' + $env:Path; Set-Location '$BASE\frontend'; Write-Host 'REACT FRONTEND STARTING...' -ForegroundColor Green; & 'C:\Program Files\nodejs\npm.cmd' run dev"

Write-Host ""
Write-Host "============================================================" -ForegroundColor Green
Write-Host "  All services and React UI started!" -ForegroundColor Green
Write-Host "============================================================" -ForegroundColor Green
Write-Host ""
Write-Host "System Access URLs:" -ForegroundColor White
Write-Host "  ★ React Frontend UI : http://localhost:5173" -ForegroundColor Green
Write-Host "  API Gateway Base    : http://localhost:8080" -ForegroundColor Yellow
Write-Host "  Eureka Dashboard    : http://localhost:8761" -ForegroundColor Yellow
Write-Host "  Auth Swagger        : http://localhost:8081/swagger-ui.html" -ForegroundColor Yellow
Write-Host "  User Swagger        : http://localhost:8082/swagger-ui.html" -ForegroundColor Yellow
Write-Host "  Wallet Swagger      : http://localhost:8083/swagger-ui.html" -ForegroundColor Yellow
Write-Host "  Transaction Swagger : http://localhost:8084/swagger-ui.html" -ForegroundColor Yellow
Write-Host "  Ledger Swagger      : http://localhost:8085/swagger-ui.html" -ForegroundColor Yellow
Write-Host "  Notification Swagger: http://localhost:8086/swagger-ui.html" -ForegroundColor Yellow
Write-Host ""
Write-Host "Demo Credentials:" -ForegroundColor White
Write-Host "  Admin : admin@example.com / Admin@123" -ForegroundColor Cyan
Write-Host "  Alice : alice@example.com / Alice@123 (Wallet: ID 1, Balance: Rs. 10,000)" -ForegroundColor Cyan
Write-Host "  Bob   : bob@example.com   / Bob@123   (Wallet: ID 2, Balance: Rs.  5,000)" -ForegroundColor Cyan
Write-Host ""
Write-Host "Wait ~30 seconds for all services to fully register with Eureka." -ForegroundColor Gray
