@echo off
cd /d "%~dp0"
javac StoreServer.java
if errorlevel 1 pause & exit /b 1
java StoreServer
pause
