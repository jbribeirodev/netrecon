@echo off
setlocal
set "PROJECT_DIR=%~dp0"
cd /d "%PROJECT_DIR%"

if exist "%PROJECT_DIR%.toolchain\jdk\jdk-17.0.21.1+2\bin\java.exe" (
    "%PROJECT_DIR%.toolchain\jdk\jdk-17.0.21.1+2\bin\java.exe" "%PROJECT_DIR%web\ApkServer.java" 8080
) else (
    java "%PROJECT_DIR%web\ApkServer.java" 8080
)
