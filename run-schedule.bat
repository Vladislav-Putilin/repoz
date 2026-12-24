@echo off
cd /d "%~dp0"
chcp 65001 > nul
java -jar "%~dp0schedule-notifier.jar"
echo.
pause
