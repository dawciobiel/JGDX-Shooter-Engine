@echo off
setlocal enabledelayedexpansion

where java >nul 2>nul || (echo java not found in PATH & exit /b 1)

for /f "tokens=3" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do set JVER=%%v
set JVER=%JVER:"=%
for /f "delims=." tokens=1" %%a in ("%JVER%") do set MAJOR=%%a

if %MAJOR% LSS 21 (
    echo Java 21+ required, found: %JVER%
    exit /b 1
)

cd /d "%~dp0.."

set JDK_JAVA_OPTIONS=-XX:+UseZGC -Xms512m -Xmx2g

java -jar build\libs\JGDX-Shooter-Engine.jar %*

endlocal

