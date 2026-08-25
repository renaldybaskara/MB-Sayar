@echo off
setlocal EnableDelayedExpansion
title MB Sayar - Build and Run
color 0B
cd /d "%~dp0"

echo ============================================
echo   MB Sayar - Build and Run
echo ============================================
echo.
echo This will build the app, and also install it
echo on a connected phone or running emulator if
echo one is found. Please wait, this can take a
echo few minutes.
echo.

REM ------------------------------------------------------------
REM Step 1: Find a Java (JDK) install to build with
REM ------------------------------------------------------------
set "JAVA_HOME_FOUND="

if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_HOME_FOUND=%JAVA_HOME%"
)

if not defined JAVA_HOME_FOUND (
    if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" (
        set "JAVA_HOME_FOUND=C:\Program Files\Android\Android Studio\jbr"
    )
)

if not defined JAVA_HOME_FOUND (
    if exist "%LOCALAPPDATA%\Programs\Android Studio\jbr\bin\java.exe" (
        set "JAVA_HOME_FOUND=%LOCALAPPDATA%\Programs\Android Studio\jbr"
    )
)

if not defined JAVA_HOME_FOUND (
    where java >nul 2>nul
    if !errorlevel! == 0 (
        set "JAVA_HOME_FOUND=SYSTEM_PATH"
    )
)

if not defined JAVA_HOME_FOUND (
    echo [PROBLEM] Could not find Java anywhere on this computer.
    echo.
    echo   FIX: Install Android Studio from
    echo        https://developer.android.com/studio
    echo        and run this again.
    echo.
    pause
    exit /b 1
)

if not "%JAVA_HOME_FOUND%"=="SYSTEM_PATH" (
    set "JAVA_HOME=%JAVA_HOME_FOUND%"
)

echo [OK] Java found.

REM ------------------------------------------------------------
REM Step 2: Find the Android SDK / adb
REM ------------------------------------------------------------
set "ADB="

if exist "local.properties" (
    for /f "usebackq tokens=1,* delims==" %%A in ("local.properties") do (
        if "%%A"=="sdk.dir" set "SDK_DIR=%%B"
    )
)

if defined SDK_DIR (
    set "SDK_DIR=!SDK_DIR:\\=\!"
    if exist "!SDK_DIR!\platform-tools\adb.exe" set "ADB=!SDK_DIR!\platform-tools\adb.exe"
)

if not defined ADB (
    if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" (
        set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
    )
)

if not defined ADB (
    echo [PROBLEM] Could not find the Android SDK.
    echo.
    echo   FIX: Open Android Studio once, let it finish setup,
    echo        then run this again.
    echo.
    pause
    exit /b 1
)

echo [OK] Android SDK found.

REM ------------------------------------------------------------
REM Step 3: Check for a connected device or emulator (optional -
REM the APK will still be built even if none is found)
REM ------------------------------------------------------------
echo.
echo Checking for a connected phone or emulator...

set "TARGET_SERIAL="
set "DEVICE_COUNT=0"
for /f "skip=1 tokens=1,2" %%A in ('"%ADB%" devices') do (
    if "%%B"=="device" (
        set /a DEVICE_COUNT+=1
        REM Check this specific device actually responds, in case
        REM more than one is listed but one is stuck/still booting.
        for /f %%C in ('"%ADB%" -s %%A shell getprop sys.boot_completed 2^>nul') do (
            if "%%C"=="1" if not defined TARGET_SERIAL set "TARGET_SERIAL=%%A"
        )
    )
)

if "%DEVICE_COUNT%"=="0" (
    echo [INFO] No phone or emulator connected - will still
    echo        build the APK file, but cannot install/launch it.
) else (
    if not defined TARGET_SERIAL (
        echo [INFO] A device was found but is not responding yet
        echo        ^(it may still be starting up^) - will still
        echo        build the APK file, but cannot install/launch it.
    ) else (
        echo [OK] Device is ready ^(%TARGET_SERIAL%^).
    )
)
echo.

REM ------------------------------------------------------------
REM Step 4: Build the APK (always happens, regardless of device)
REM ------------------------------------------------------------
echo Building the app now, please wait...
echo.
if defined TARGET_SERIAL set "ANDROID_SERIAL=%TARGET_SERIAL%"
call "%~dp0gradlew.bat" assembleDebug > "%TEMP%\mbsayar_build.log" 2>&1
set "BUILD_RESULT=!errorlevel!"
type "%TEMP%\mbsayar_build.log"

if not "!BUILD_RESULT!"=="0" (
    echo.
    echo ============================================
    echo [PROBLEM] The build failed.
    echo ============================================
    echo Something went wrong while building the app.
    echo.
    echo   FIX: Copy this whole window and share it
    echo        with whoever set up this project.
    echo.
    pause
    exit /b 1
)

echo.
echo [OK] App built successfully.
for %%F in ("%~dp0app\build\outputs\apk\debug\MB-Sayar-*-debug.apk") do (
    echo      APK file: %%F
)
echo.

REM ------------------------------------------------------------
REM Step 5: Install and launch on the device, if one was found
REM ------------------------------------------------------------
if not defined TARGET_SERIAL (
    echo No device/emulator was available, so the app was built
    echo but not installed anywhere. Copy the APK file above onto
    echo a phone to install it, or connect a device/start an
    echo emulator and run this file again to install automatically.
    echo.
    echo ============================================
    echo   Done! APK is ready.
    echo ============================================
    echo.
    pause
    exit /b 0
)

echo Installing on the device, please wait...
"%ADB%" -s %TARGET_SERIAL% install -r "%~dp0app\build\outputs\apk\debug\app-debug.apk" > "%TEMP%\mbsayar_install.log" 2>&1
if !errorlevel! neq 0 (
    echo.
    echo [PROBLEM] Could not install the app on the device.
    type "%TEMP%\mbsayar_install.log"
    echo.
    echo   FIX: On the phone/emulator, uninstall any existing
    echo        "MB Sayar" app, then run this file again.
    echo.
    pause
    exit /b 1
)

echo [OK] App installed successfully.
echo Launching MB Sayar...
"%ADB%" -s %TARGET_SERIAL% shell am start -n com.mbsayar.app/.MainActivity >nul 2>nul

echo.
echo ============================================
echo   Done! MB Sayar should now be open.
echo ============================================
echo.
pause
