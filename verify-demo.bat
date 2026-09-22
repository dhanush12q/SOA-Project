@echo off
title Verifying Digital Wallet APIs and Ledger Invariants
echo ============================================================
echo   Running Automated Verification Suite
echo ============================================================
echo.

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0demo-verification.ps1"
pause
