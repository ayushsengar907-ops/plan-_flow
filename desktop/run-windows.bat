@echo off
setlocal
cd /d "%~dp0.."

if "%~1"=="package" (
    echo Building PlanFlow Windows installers (.msi and .exe)...
    call gradlew.bat -p desktop packageMsi packageExe
    echo.
    echo Built installers can be found in:
    echo   desktop\build\compose\binaries\main\msi\
    echo   desktop\build\compose\binaries\main\exe\
    pause
) else (
    echo Launching PlanFlow Desktop on Windows...
    call gradlew.bat -p desktop run
)
