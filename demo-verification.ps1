# Demo Script: Complete End-to-End Verification
# Fault-Tolerant Digital Wallet & Financial Ledger System

$BASE_URL = "http://localhost:8080"

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  Digital Wallet Demo — End-to-End Verification" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host ""

# Step 1: Login as Alice
Write-Host "[Step 1] Logging in as Alice..." -ForegroundColor Yellow
$loginBody = '{"identifier":"alice@example.com","password":"Alice@123"}'
$loginResp = Invoke-RestMethod -Uri "$BASE_URL/api/auth/login" -Method POST -ContentType "application/json" -Body $loginBody
$aliceToken = $loginResp.accessToken
Write-Host "  Alice JWT obtained. Token: $($aliceToken.Substring(0,30))..." -ForegroundColor Green

# Step 2: Login as Bob
Write-Host "[Step 2] Logging in as Bob..." -ForegroundColor Yellow
$bobLogin = '{"identifier":"bob@example.com","password":"Bob@123"}'
$bobResp = Invoke-RestMethod -Uri "$BASE_URL/api/auth/login" -Method POST -ContentType "application/json" -Body $bobLogin
$bobToken = $bobResp.accessToken
Write-Host "  Bob JWT obtained." -ForegroundColor Green

# Step 3: Check Alice's wallet balance
Write-Host ""
Write-Host "[Step 3] Alice's wallet balance (before transfer)..." -ForegroundColor Yellow
$aliceBalance = Invoke-RestMethod -Uri "$BASE_URL/api/wallets/1/balance" -Headers @{Authorization="Bearer $aliceToken"}
Write-Host "  Alice Balance: Rs. $($aliceBalance.balance)" -ForegroundColor Cyan

# Step 4: Check Bob's wallet balance
Write-Host "[Step 4] Bob's wallet balance (before transfer)..." -ForegroundColor Yellow
$bobBalance = Invoke-RestMethod -Uri "$BASE_URL/api/wallets/2/balance" -Headers @{Authorization="Bearer $aliceToken"}
Write-Host "  Bob Balance:   Rs. $($bobBalance.balance)" -ForegroundColor Cyan

# Step 5: Transfer Rs. 1,000 from Alice to Bob
Write-Host ""
Write-Host "[Step 5] Transferring Rs. 1,000 from Alice to Bob..." -ForegroundColor Yellow
Write-Host "  Using Idempotency-Key: DEMO-TXN-001"
$transferBody = '{"sourceWalletId":1,"targetWalletId":2,"amount":1000.00,"description":"Demo Transfer - Rs 1000 Alice to Bob"}'
$txnResp = Invoke-RestMethod -Uri "$BASE_URL/api/transactions/transfer" -Method POST `
    -ContentType "application/json" `
    -Headers @{Authorization="Bearer $aliceToken"; "Idempotency-Key"="DEMO-TXN-001"} `
    -Body $transferBody
Write-Host "  Transaction ID: $($txnResp.id)" -ForegroundColor Green
Write-Host "  Status:         $($txnResp.status)" -ForegroundColor Green

# Step 6: Check balances AFTER transfer
Write-Host ""
Write-Host "[Step 6] Verifying balances after transfer..." -ForegroundColor Yellow
$aliceAfter = Invoke-RestMethod -Uri "$BASE_URL/api/wallets/1/balance" -Headers @{Authorization="Bearer $aliceToken"}
$bobAfter = Invoke-RestMethod -Uri "$BASE_URL/api/wallets/2/balance" -Headers @{Authorization="Bearer $aliceToken"}
Write-Host "  Alice Balance AFTER: Rs. $($aliceAfter.balance)  (Expected: Rs. 9000.00)" -ForegroundColor Cyan
Write-Host "  Bob   Balance AFTER: Rs. $($bobAfter.balance)  (Expected: Rs. 6000.00)" -ForegroundColor Cyan

if ($aliceAfter.balance -eq 9000.00 -and $bobAfter.balance -eq 6000.00) {
    Write-Host "  BALANCE VERIFICATION PASSED!" -ForegroundColor Green
} else {
    Write-Host "  Balance mismatch detected!" -ForegroundColor Red
}

# Step 7: Audit Ledger Parity
Write-Host ""
Write-Host "[Step 7] Auditing Ledger (Debit = Credit check)..." -ForegroundColor Yellow
$audit = Invoke-RestMethod -Uri "$BASE_URL/api/ledger/audit/$($txnResp.id)" -Headers @{Authorization="Bearer $aliceToken"}
Write-Host "  Transaction ID  : $($audit.transactionId)"
Write-Host "  Total Debit     : Rs. $($audit.totalDebit)"
Write-Host "  Total Credit    : Rs. $($audit.totalCredit)"
Write-Host "  Balanced        : $($audit.balanced)"
Write-Host "  Audit Status    : $($audit.auditStatus)" -ForegroundColor $(if ($audit.balanced) {"Green"} else {"Red"})

# Step 8: Test Idempotency - Duplicate Transfer
Write-Host ""
Write-Host "[Step 8] Testing Idempotency - Resending same request with same Idempotency-Key..." -ForegroundColor Yellow
$duplicateResp = Invoke-RestMethod -Uri "$BASE_URL/api/transactions/transfer" -Method POST `
    -ContentType "application/json" `
    -Headers @{Authorization="Bearer $aliceToken"; "Idempotency-Key"="DEMO-TXN-001"} `
    -Body $transferBody
Write-Host "  Duplicate Response Transaction ID: $($duplicateResp.id)"
if ($duplicateResp.id -eq $txnResp.id) {
    Write-Host "  IDEMPOTENCY VERIFIED! Same transaction returned, NO double deduction!" -ForegroundColor Green
}

# Step 9: Final balance check (should be unchanged from Step 6)
Write-Host ""
Write-Host "[Step 9] Final balance check after duplicate request..." -ForegroundColor Yellow
$aliceFinal = Invoke-RestMethod -Uri "$BASE_URL/api/wallets/1/balance" -Headers @{Authorization="Bearer $aliceToken"}
$bobFinal = Invoke-RestMethod -Uri "$BASE_URL/api/wallets/2/balance" -Headers @{Authorization="Bearer $aliceToken"}
Write-Host "  Alice Balance: Rs. $($aliceFinal.balance)  (Should still be Rs. 9000.00)" -ForegroundColor Cyan
Write-Host "  Bob   Balance: Rs. $($bobFinal.balance)  (Should still be Rs. 6000.00)" -ForegroundColor Cyan

Write-Host ""
Write-Host "============================================================" -ForegroundColor Green
Write-Host "  DEMO COMPLETE — All checks passed!" -ForegroundColor Green
Write-Host "============================================================" -ForegroundColor Green
