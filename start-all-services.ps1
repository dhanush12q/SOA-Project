# Startup Script for Digital Wallet System
# Starts all 8 services in correct order with proper delays

$MVN  = "C:\Users\dhanu\apache-maven-3.9.9\bin\mvn.cmd"
$BASE = "C:\Users\dhanu\Documents\SOA-Project"
$NODE = "C:\Program Files\nodejs\npm.cmd"

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  Fault-Tolerant Digital Wallet & Ledger System Startup"     -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host ""

# ── Helper: launch a service in background ────────────────────────────────────
function Start-Service {
    param(
        [string]$Label,
        [string]$ServiceDir,
        [string]$JarPattern,
        [int]   $WaitSec = 3
    )
    $jarItem = Get-Item "$ServiceDir\target\$JarPattern" -ErrorAction SilentlyContinue
    if (-not $jarItem) {
        Write-Host "  [ERROR] Jar not found for $Label in $ServiceDir\target!" -ForegroundColor Red
        return
    }
    $jarPath = $jarItem.FullName
    Write-Host "  Starting $Label ..." -ForegroundColor Cyan
    Start-Process -FilePath "java" -ArgumentList "-jar", "`"$jarPath`"" -WorkingDirectory $ServiceDir
    if ($WaitSec -gt 0) { Start-Sleep -Seconds $WaitSec }
}

# ── Step 0: Stop any running Java microservice processes to release file locks ─
Write-Host "[0/2] Stopping any existing Java microservice processes..." -ForegroundColor Yellow
Get-Process java -ErrorAction SilentlyContinue | Stop-Process -Force
Start-Sleep -Seconds 2

# ── Step 1: Build ─────────────────────────────────────────────────────────────
Write-Host "[1/2] Building all modules (skipping tests)..." -ForegroundColor Yellow
Push-Location $BASE
& $MVN clean install -DskipTests -q
if ($LASTEXITCODE -ne 0) {
    Write-Host "BUILD FAILED! Retrying with package (without clean)..." -ForegroundColor Yellow
    & $MVN package -DskipTests -q
    if ($LASTEXITCODE -ne 0) {
        Write-Host "BUILD FAILED! Check errors above." -ForegroundColor Red
        Pop-Location
        exit 1
    }
}
Pop-Location
Write-Host "  Build successful!" -ForegroundColor Green
Write-Host ""

# ── Step 2: Start back-end services ──────────────────────────────────────────
Write-Host "[2/2] Starting microservices..." -ForegroundColor Yellow
Write-Host ""

Start-Service -Label "[1/8] Service Registry (Eureka)" -ServiceDir "$BASE\service-registry"  -JarPattern "service-registry*.jar"  -WaitSec 15
Start-Service -Label "[2/8] API Gateway"               -ServiceDir "$BASE\api-gateway"        -JarPattern "api-gateway*.jar"        -WaitSec 5
Start-Service -Label "[3/8] Auth Service"              -ServiceDir "$BASE\auth-service"       -JarPattern "auth-service*.jar"       -WaitSec 5
Start-Service -Label "[4/8] User Service"              -ServiceDir "$BASE\user-service"       -JarPattern "user-service*.jar"       -WaitSec 3
Start-Service -Label "[5/8] Wallet Service"            -ServiceDir "$BASE\wallet-service"     -JarPattern "wallet-service*.jar"     -WaitSec 3
Start-Service -Label "[6/8] Transaction Service"       -ServiceDir "$BASE\transaction-service"-JarPattern "transaction-service*.jar"-WaitSec 3
Start-Service -Label "[7/8] Ledger Service"            -ServiceDir "$BASE\ledger-service"     -JarPattern "ledger-service*.jar"     -WaitSec 3
Start-Service -Label "[8/8] Notification Service"      -ServiceDir "$BASE\notification-service"-JarPattern "notification-service*.jar"-WaitSec 3

# ── Step 3: Start front-end ───────────────────────────────────────────────────
Write-Host "  Starting React + Vite UI..." -ForegroundColor Cyan
$frontendCmd = "`$env:Path = 'C:\Program Files\nodejs;' + `$env:Path; Set-Location '$BASE\frontend'; Write-Host 'REACT FRONTEND STARTING...' -ForegroundColor Green; & 'C:\Program Files\nodejs\npm.cmd' run dev"
Start-Process powershell -ArgumentList "-NoExit", "-Command", $frontendCmd

# ── Summary ───────────────────────────────────────────────────────────────────
Write-Host ""
Write-Host "============================================================" -ForegroundColor Green
Write-Host "  All services and React UI started!"                         -ForegroundColor Green
Write-Host "============================================================" -ForegroundColor Green
Write-Host ""
Write-Host "System Access URLs:" -ForegroundColor White
Write-Host "  * React Frontend UI  : http://localhost:5173"          -ForegroundColor Green
Write-Host "  * API Gateway        : http://localhost:8080"          -ForegroundColor Yellow
Write-Host "  * Eureka Dashboard   : http://localhost:8761"          -ForegroundColor Yellow
Write-Host "  * Auth Swagger       : http://localhost:8081/swagger-ui.html" -ForegroundColor Yellow
Write-Host "  * User Swagger       : http://localhost:8082/swagger-ui.html" -ForegroundColor Yellow
Write-Host "  * Wallet Swagger     : http://localhost:8083/swagger-ui.html" -ForegroundColor Yellow
Write-Host "  * Transaction Swagger: http://localhost:8084/swagger-ui.html" -ForegroundColor Yellow
Write-Host "  * Ledger Swagger     : http://localhost:8085/swagger-ui.html" -ForegroundColor Yellow
Write-Host "  * Notification Swagger:http://localhost:8086/swagger-ui.html" -ForegroundColor Yellow
Write-Host ""
Write-Host "Demo Credentials:" -ForegroundColor White
Write-Host "  Admin : admin@example.com / Admin@123"                              -ForegroundColor Cyan
Write-Host "  Alice : alice@example.com / Alice@123  (Wallet ID 1, Rs. 10,000)"  -ForegroundColor Cyan
Write-Host "  Bob   : bob@example.com   / Bob@123    (Wallet ID 2, Rs.  5,000)"  -ForegroundColor Cyan
Write-Host ""
Write-Host "Wait ~30 seconds for all services to register with Eureka." -ForegroundColor Gray
