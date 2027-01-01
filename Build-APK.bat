@echo off
cd /d "%~dp0"
echo ========================================================
echo           BUILD ANDROID APK (Army2Promax)
echo ========================================================
call gradlew.bat :android:assembleRelease
if %errorlevel% neq 0 (
    echo.
    echo [LOI] Build APK that bai!
    pause
    exit /b %errorlevel%
)
if not exist "Army237Max_Release" mkdir "Army237Max_Release"
copy /y "android\build\outputs\apk\release\android-release.apk" "Army237Max_Release\Army237Max.apk" >nul
echo.
echo ========================================================
echo [OK] Build APK thanh cong!
echo File APK da duoc luu tai: Army237Max_Release\Army237Max.apk
echo ========================================================
pause

