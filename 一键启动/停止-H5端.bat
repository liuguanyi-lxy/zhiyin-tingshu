@echo off
title Tingshu - Stop H5

set "VM_IP=192.168.13.100"

echo ======================================================================
echo        Tingshu - Stop H5
echo ======================================================================
echo.

echo [1/2] Stopping Vite on port 5173...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$p = Get-NetTCPConnection -LocalPort 5173 -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique; if ($p) { $p | ForEach-Object { Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue }; exit 0 } else { exit 1 }"
if errorlevel 1 (
    echo       No running H5 dev server found
) else (
    echo       [OK] H5 dev server stopped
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
