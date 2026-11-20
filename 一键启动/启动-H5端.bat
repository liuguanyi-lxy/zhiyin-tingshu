@echo off
title Tingshu - H5 Launcher

set "REPO=%~dp0.."
set "VM_IP=192.168.13.100"
set "VMRUN=E:\VMware\vmrun.exe"
set "VMX=E:\linux_xuniji\Red Hat Enterprise Linux 7 64 λ.vmx"

echo ======================================================================
echo        Tingshu - H5 Launcher
echo        Backend : VM Docker Compose cluster
echo        Frontend: tingshu-web (Vite + Vue3)
echo ======================================================================
echo.

echo [1/4] Checking VM %VM_IP% ...
ssh -o BatchMode=yes -o ConnectTimeout=5 root@%VM_IP% "echo ok" >nul 2>&1
if not errorlevel 1 goto vm_ready

echo       VM not responding, trying to wake it up...
if not exist "%VMRUN%" (
    echo [ERROR] vmrun not found: %VMRUN%
    pause & exit /b 1
)
"%VMRUN%" start "%VMX%" nogui >nul 2>&1
for /l %%i in (1,1,45) do (
    ping -n 3 127.0.0.1 >nul
    ssh -o BatchMode=yes -o ConnectTimeout=5 root@%VM_IP% "echo ok" >nul 2>&1 && goto vm_ready
)
echo [ERROR] VM not ready within 90s. Start VMware manually and retry.
pause & exit /b 1

:vm_ready
echo       [OK] VM is ready

echo.
echo [2/4] Starting backend containers...
ssh -o BatchMode=yes -o ConnectTimeout=10 root@%VM_IP% "docker update --restart unless-stopped seata-server >/dev/null 2>&1 || true; docker start seata-server >/dev/null 2>&1 || true; cd /opt/tingshu-compose && docker compose up -d"
if errorlevel 1 (
    echo [ERROR] docker compose up failed. Check Docker and /opt/tingshu-compose on the VM.
    pause & exit /b 1
)
ssh -o BatchMode=yes -o ConnectTimeout=10 root@%VM_IP% "docker start tingshu-gateway >/dev/null 2>&1 || true; docker start tingshu-nginx >/dev/null 2>&1 || true" >nul 2>&1

echo       Waiting for backend (max 90s)...
set "GW_READY="
for /l %%i in (1,1,45) do (
    curl -s -f -o nul --max-time 3 http://%VM_IP%/api/album/category/findAllCategory1 >nul 2>&1 && (set "GW_READY=1" & goto gw_ready)
    ping -n 3 127.0.0.1 >nul
)
:gw_ready
if defined GW_READY (
    echo       [OK] Nginx + gateway is responding
) else (
    echo       [WARN] Backend not ready in 90s, H5 may report network errors.
)

echo.
echo [3/4] Starting H5 frontend (Vite)...
netstat -ano | findstr ":5173" | findstr "LISTENING" >nul 2>&1
if not errorlevel 1 (
    echo       [OK] Port 5173 already in use, reusing it
    goto h5_started
)

start "Tingshu-H5-Dev" "%~dp0run-h5-dev.bat"
echo       Waiting for Vite (max 60s)...
set "H5_READY="
for /l %%i in (1,1,30) do (
    curl -s -f -o nul --max-time 2 http://localhost:5173/ >nul 2>&1 && (set "H5_READY=1" & goto h5_ready)
    ping -n 3 127.0.0.1 >nul
)
:h5_ready
if defined H5_READY (
    echo       [OK] Vite is responding
) else (
    echo       [WARN] Vite not ready in 60s. Check the dev server window.
)

:h5_started
echo.
echo [4/4] Opening browser...
start "" "http://localhost:5173"

echo.
echo ======================================================================
echo   H5 side is up
echo   Page :  http://localhost:5173
echo   API  :  http://%VM_IP%/api/...
echo   Stop :  double-click the "stop H5" bat
echo ======================================================================
pause
