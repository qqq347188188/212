@echo off
chcp 65001 >nul
title 本地编译 AI 助手 APK

echo ========================================
echo   AI 助手 - 本地编译
echo ========================================
echo.

cd /d "%~dp0"

where gradle >nul 2>nul
if %errorlevel% neq 0 (
    echo [错误] 未找到 gradle 命令
    echo.
    echo 请安装 Android Studio 或独立 Gradle 后重试
    echo Android Studio 下载: https://developer.android.com/studio
    echo.
    pause
    exit /b 1
)

echo [1/2] 检查 Android SDK...
if not defined ANDROID_HOME (
    if exist "%LOCALAPPDATA%\Android\Sdk" (
        set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
    ) else if exist "%USERPROFILE%\AppData\Local\Android\Sdk" (
        set "ANDROID_HOME=%USERPROFILE%\AppData\Local\Android\Sdk"
    ) else (
        echo [警告] 未找到 Android SDK，编译可能失败
    )
)

echo.
echo [2/2] 开始编译...
gradle assembleRelease --no-daemon

if %errorlevel% equ 0 (
    echo.
    echo ========================================
    echo   编译成功！
    echo   APK 位置: app\build\outputs\apk\release\app-release.apk
    echo ========================================
) else (
    echo.
    echo ========================================
    echo   编译失败，请检查错误信息
    echo ========================================
)

echo.
pause
