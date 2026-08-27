@echo off
echo ===================================================
echo   DYNAMIC ISLAND PRO - FAST LOCAL INSTALL TO PHONE
echo ===================================================
echo.

set ADB=C:\Users\%USERNAME%\AppData\Local\Android\Sdk\platform-tools\adb.exe

echo 1. Memeriksa koneksi HP via ADB...
"%ADB%" devices
echo.

echo 2. Meng-compile dan menginstall aplikasi langsung ke HP...
cd /d "%~dp0android-app"
call .\gradlew.bat installDebug
if %ERRORLEVEL% neq 0 (
    echo.
    echo [GAGAL] Pastikan HP terhubung dengan kabel USB dan USB Debugging aktif!
    pause
    exit /b %ERRORLEVEL%
)

echo.
echo 3. Mengaktifkan izin kontrol ikon sistem asli (WRITE_SECURE_SETTINGS)...
"%ADB%" shell pm grant com.dynamic.island android.permission.WRITE_SECURE_SETTINGS

echo.
echo 4. Membuka aplikasi di layar HP Anda...
"%ADB%" shell am start -n com.dynamic.island/.MainActivity

echo.
echo ===================================================
echo   SUKSES! Aplikasi telah diperbarui di layar HP!
echo ===================================================
echo.
pause
