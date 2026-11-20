@echo off
title Tingshu - Stop MiniProgram

set "VM_IP=192.168.13.100"

echo ======================================================================
echo        Tingshu - Stop MiniProgram
echo ======================================================================
echo.

echo [1/2] Closing WeChat DevTools...
tasklist /FI "IMAGENAME eq wechatdevtools.exe" 2>nul | findstr /I "wechatdevtools.exe" >nul
if errorlevel 1 (
    echo       WeChat DevTools is not running
) else (
    taskkill /IM wechatdevtools.exe /T /F >nul 2>&1
    echo       [OK] WeChat DevTools closed
)

echo.
echo [2/2] Backend containers (shared by MiniProgram and H5)...
set "STOP_BACKEND="
set /p "STOP_BACKEND=Also stop the backend containers? [y/N]: "
if /i "%STOP_BACKEND%"=="y" (
    ssh -o BatchMode=yes -o ConnectTimeout=10 root@%VM_IP% "cd /opt/tingshu-compose && docker compose down"
    if errorlevel 1 (
        echo [ERROR] Failed to stop backend. Check SSH and Docker on the VM.
    ) else (
        echo [OK] Backend containers stopped
    )
) else (
    echo       Backend containers kept running
)

echo.
pause
