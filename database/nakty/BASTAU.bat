@echo off
rem Copies the real database of the app from the emulator into this folder every 3 seconds.
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"
title MuzKatalog database

set "SDK=%LOCALAPPDATA%\Android\Sdk"
if not exist "%SDK%\platform-tools\adb.exe" if defined ANDROID_HOME set "SDK=%ANDROID_HOME%"
set "ADB=%SDK%\platform-tools\adb.exe"
set "SQL=%SDK%\platform-tools\sqlite3.exe"
set "PKG=kz.student.muzkatalog"
set "TMPDB=%TEMP%\muzkatalog_copy.db"

if not exist "%ADB%" (
    echo ERROR 1: adb.exe not found in "%SDK%\platform-tools"
    pause
    exit /b 1
)
if not exist "%SQL%" echo NOTE: sqlite3.exe not found, only muzkatalog.db will be updated.
echo Working. Keep this window open. To stop, close it.

:loop
set "DEV="
for /f "skip=1 tokens=1,2" %%A in ('call "%ADB%" devices') do if "%%B"=="device" if not defined DEV set "DEV=%%A"
if not defined DEV (
    echo %TIME:~0,8%  waiting for the emulator...
    goto wait
)

del /q "%TMPDB%" "%TMPDB%-wal" "%TMPDB%-shm" 2>nul
"%ADB%" -s %DEV% exec-out run-as %PKG% cat databases/muzkatalog.db > "%TMPDB%" 2>nul
"%ADB%" -s %DEV% exec-out run-as %PKG% cat databases/muzkatalog.db-wal > "%TMPDB%-wal" 2>nul

rem A real database is never this small: a short file is an error message.
set "SIZE=0"
for %%F in ("%TMPDB%") do set "SIZE=%%~zF"
if !SIZE! LSS 4096 (
    echo %TIME:~0,8%  waiting for the app: press Run in Android Studio...
    goto wait
)
set "WAL=0"
for %%F in ("%TMPDB%-wal") do set "WAL=%%~zF"
if !WAL! LSS 4096 del /q "%TMPDB%-wal" 2>nul

if exist "%SQL%" (
    "%SQL%" "%TMPDB%" "PRAGMA journal_mode=DELETE;" >nul 2>nul
    "%SQL%" "%TMPDB%" < akkaunttar.sql > "%TEMP%\akkaunttar_copy.md" 2>nul
    if not errorlevel 1 call :update "%TEMP%\akkaunttar_copy.md" "AKKAUNTTAR.md"
) else (
    if exist "%TMPDB%-wal" copy /y "%TMPDB%-wal" "muzkatalog.db-wal" >nul 2>nul
)
call :update "%TMPDB%" "muzkatalog.db"

:wait
ping -n 4 127.0.0.1 >nul
goto loop

:update
fc /b %1 %2 >nul 2>nul
if not errorlevel 1 exit /b 0
copy /y %1 %2 >nul 2>nul
if errorlevel 1 (echo %TIME:~0,8%  %~2 is busy, trying again...) else (echo %TIME:~0,8%  %~2 updated)
exit /b 0
