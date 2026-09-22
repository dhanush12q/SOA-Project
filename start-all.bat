@echo off
title Starting Fault-Tolerant Digital Wallet Microservices
echo ============================================================
echo   Fault-Tolerant Digital Wallet System Startup
echo ============================================================
echo.

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0start-all-services.ps1"
pause
