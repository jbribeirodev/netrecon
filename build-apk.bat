@echo off
setlocal
set "PROJECT_DIR=%~dp0"
set "GRADLE_OPTS=-Djavax.net.ssl.trustStoreType=Windows-ROOT"

if exist "%PROJECT_DIR%.toolchain\gradle\gradle-8.7\bin\gradle.bat" (
    set "JAVA_HOME=%PROJECT_DIR%.toolchain\jdk\jdk-17.0.21.1+2"
    set "ANDROID_SDK_ROOT=%PROJECT_DIR%.toolchain\android-sdk"
    set "ANDROID_HOME=%PROJECT_DIR%.toolchain\android-sdk"
    set "GRADLE_BIN=%PROJECT_DIR%.toolchain\gradle\gradle-8.7\bin\gradle.bat"
    set "GRADLE_USER_HOME=%PROJECT_DIR%.toolchain\gradle-home"
    set "PATH=%JAVA_HOME%\bin;%ANDROID_SDK_ROOT%\platform-tools;%PATH%"
) else (
    set "GRADLE_BIN=gradle"
)

cd /d "%PROJECT_DIR%"
call "%GRADLE_BIN%" assembleDebug --no-daemon --stacktrace
if %ERRORLEVEL% NEQ 0 (
    echo [ERRO] Falha na compilacao do APK.
    exit /b %ERRORLEVEL%
)
echo.
echo [OK] APK gerado com sucesso em:
echo %PROJECT_DIR%app\build\outputs\apk\debug\app-debug.apk
