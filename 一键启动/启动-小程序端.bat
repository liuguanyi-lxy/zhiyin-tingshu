@echo off
title Tingshu - MiniProgram Launcher

set "REPO=%~dp0.."
set "VM_IP=192.168.13.100"
set "VMRUN=E:\VMware\vmrun.exe"
set "VMX=E:\linux_xuniji\Red Hat Enterprise Linux 7 64 位.vmx"
set "WECHAT=D:\微信web开发者工具\wechatdevtools.exe"

echo ======================================================================
echo        Tingshu - MiniProgram Launcher
echo        Backend : VM Docker Compose cluster
echo        Frontend: WeChat DevTools (mp-weixin)
echo ======================================================================
echo.

echo [1/3] Checking VM %VM_IP% ...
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
echo [2/3] Starting backend containers...
ssh -o BatchMode=yes -o ConnectTimeout=10 root@%VM_IP% "docker update --restart unless-stopped seata-server >/dev/null 2>&1 || true; docker start seata-server >/dev/null 2>&1 || true; cd /opt/tingshu-compose && docker compose up -d"
if errorlevel 1 (
    echo [ERROR] docker compose up failed. Check Docker and /opt/tingshu-compose on the VM.
    pause & exit /b 1
)
ssh -o BatchMode=yes -o ConnectTimeout=10 root@%VM_IP% "docker start tingshu-gateway >/dev/null 2>&1 || true; docker start tingshu-nginx >/dev/null 2>&1 || true" >nul 2>&1

echo       Waiting for gateway (max 90s)...
set "GW_READY="
for /l %%i in (1,1,45) do (
    curl -s -f -o nul --max-time 3 http://%VM_IP%:8500/api/album/category/findAllCategory1 >nul 2>&1 && (set "GW_READY=1" & goto gw_ready)
    ping -n 3 127.0.0.1 >nul
)
:gw_ready
if defined GW_READY (
    echo       [OK] Gateway 8500 is responding
) else (
    echo       [WARN] Gateway not responding in 90s, frontend may fail.
)

echo.
echo [3/3] Opening WeChat DevTools...
if not exist "%WECHAT%" (
    echo [WARN] WeChat DevTools not found: %WECHAT%
    echo        Open it manually and import: %REPO%\mp-weixin
) else (
    start "" "%WECHAT%" "%REPO%\mp-weixin"
    echo       [OK] WeChat DevTools started
)

echo.
echo ======================================================================
echo   MiniProgram side is up
echo   API :  http://%VM_IP%/api/...
echo   GW  :  http://%VM_IP%:8500
echo ======================================================================
pause
