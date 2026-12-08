@echo off
echo ====================================================
echo   SlideshowKioskApp Device Owner Setup
echo ====================================================
echo.
echo Please ensure the following:
echo 1. The Android device is connected to the PC via USB.
echo 2. USB Debugging is ENABLED in Developer Options.
echo 3. ALL ACCOUNTS (Google, Samsung, etc.) are temporarily REMOVED from the device.
echo    * IMPORTANT: If accounts exist, the setup WILL FAIL. You can log back in later.
echo.
pause
echo.
set "ADB_CMD=adb"
if exist "%~dp0adb.exe" (
    set "ADB_CMD=%~dp0adb.exe"
) else (
    where adb >nul 2>nul
    if %errorlevel% neq 0 (
        if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" (
            set "ADB_CMD=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
        ) else (
            echo [ERROR] adb command not found.
            echo Please place adb.exe in the same folder as this script,
            echo or install Android Studio.
            pause
            exit /b
        )
    )
)

echo Checking connected devices...
"%ADB_CMD%" devices
echo.
echo Registering SlideshowKioskApp as Device Owner...
"%ADB_CMD%" shell dpm set-device-owner com.example.slideshowkioskapp/.KioskDeviceAdminReceiver
if %errorLevel% neq 0 (
    echo.
    echo ----------------------------------------------------
    echo [ERROR] Failed to set Device Owner!
    echo.
    echo Troubleshooting:
    echo - Check if any Google/Samsung accounts are still logged in.
    echo - Check if the app is already installed.
    echo - Allow the USB Debugging prompt on the device screen.
    echo ----------------------------------------------------
) else (
    echo.
    echo ----------------------------------------------------
    echo [SUCCESS] Device Owner setup completed successfully!
    echo.
    echo You may now log back into your accounts.
    echo The app will now work in full Kiosk lock mode.
    echo ----------------------------------------------------
)
echo.
pause
