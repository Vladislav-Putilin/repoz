@echo off
setlocal
cd /d "%~dp0"
call mvnw.cmd -q compile
if errorlevel 1 exit /b 1
set "APP_JAVA=java"
if defined JAVA_HOME set "APP_JAVA=%JAVA_HOME%\bin\java.exe"
"%APP_JAVA%" --list-modules | findstr /b "javafx.controls" >nul
if errorlevel 1 (
    call mvnw.cmd javafx:run
) else (
    "%APP_JAVA%" --module-path target\classes --module com.example.repoz2/com.example.repoz2.Launcher
)
