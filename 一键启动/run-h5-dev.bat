@echo off
title Tingshu - H5 Dev Server (Vite)

cd /d "%~dp0..\tingshu-web"
if errorlevel 1 (
    echo [ERROR] tingshu-web directory not found.
    pause & exit /b 1
)
if not exist "node_modules" (
    echo [WARN] node_modules not found. Run this first in that directory:
    echo        npm install --registry=https://registry.npmmirror.com
    pause & exit /b 1
)

echo ======================================================================
echo   Tingshu H5 Dev Server
echo   URL  : http://localhost:5173
echo   Close this window to stop the server
echo ======================================================================
echo.
npm run dev
pause
