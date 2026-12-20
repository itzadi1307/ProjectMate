@echo off
title Smart Project Team Formation System - Web Server
echo ==================================================================
echo   Starting Smart Team Formation Web Server (Java + MySQL)
echo ==================================================================
cd /d "%~dp0"

echo [1/3] Compiling Java backend and models...
javac -cp ".;stf/lib/mysql-connector-j.jar;stf/src" -d . BackendServer.java stf/src/*.java stf/src/models/*.java
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Java compilation failed! Please check errors above.
    pause
    exit /b %ERRORLEVEL%
)

echo [2/3] Launching web browser at http://localhost:8080 ...
start "" "http://localhost:8080"

echo [3/3] Starting Backend HTTP Server...
echo ==================================================================
echo   Application URL: http://localhost:8080
echo   Press Ctrl+C in this CMD window to stop the server.
echo ==================================================================
java -cp ".;stf/lib/mysql-connector-j.jar;stf/src;stf/bin" BackendServer
pause
