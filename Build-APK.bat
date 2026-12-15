@echo off
cd /d "%~dp0"
echo ========================================================
echo           BUILD ANDROID APK (Army2Promax)
echo ========================================================
call gradlew.bat :android:assembleDebug
if %errorlevel% neq 0 (
    echo.
    echo [LOI] Build APK that bai!
    pause
    exit /b %errorlevel%
)
if not exist "Army2Promax_Release" mkdir "Army2Promax_Release"
copy /y "android\build\outputs\apk\debug\android-debug.apk" "Army2Promax_Release\Army2Promax.apk" >nul
echo.
echo ========================================================
echo [OK] Build APK thanh cong!
echo File APK da duoc luu tai: Army2Promax_Release\Army2Promax.apk
echo ========================================================
pause

