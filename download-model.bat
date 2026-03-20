@echo off
chcp 65001 >nul
:: ================================================================
:: EldenCall - Whisper 模型下载脚本（Windows）
:: ================================================================
:: 用法：download-model.bat [模型名称]
:: 示例：download-model.bat base
:: 可选模型：tiny | base | small | medium | large-v3
:: ================================================================

set MODEL_NAME=%1
if "%MODEL_NAME%"=="" set MODEL_NAME=base

set MODEL_DIR=models
set BASE_URL=https://huggingface.co/ggerganov/whisper.cpp/resolve/main

if "%MODEL_NAME%"=="tiny"     set FILE_NAME=ggml-tiny.bin    & set FILE_SIZE=~75MB
if "%MODEL_NAME%"=="base"     set FILE_NAME=ggml-base.bin    & set FILE_SIZE=~142MB
if "%MODEL_NAME%"=="small"    set FILE_NAME=ggml-small.bin   & set FILE_SIZE=~466MB
if "%MODEL_NAME%"=="medium"   set FILE_NAME=ggml-medium.bin  & set FILE_SIZE=~1.5GB
if "%MODEL_NAME%"=="large-v3" set FILE_NAME=ggml-large-v3.bin & set FILE_SIZE=~3.1GB

if "%FILE_NAME%"=="" (
    echo 错误：未知模型名称 "%MODEL_NAME%"
    echo 可用模型：tiny ^| base ^| small ^| medium ^| large-v3
    exit /b 1
)

set DOWNLOAD_URL=%BASE_URL%/%FILE_NAME%
set OUTPUT_PATH=%MODEL_DIR%\%FILE_NAME%

echo ========================================================
echo   EldenCall - Whisper 模型下载
echo ========================================================
echo   模型：%MODEL_NAME% (%FILE_SIZE%)
echo   目标：%OUTPUT_PATH%
echo ========================================================

if not exist "%MODEL_DIR%" mkdir "%MODEL_DIR%"

if exist "%OUTPUT_PATH%" (
    echo   [!] 模型文件已存在，跳过下载。
    exit /b 0
)

echo   正在下载，请稍候...
curl -L --progress-bar -o "%OUTPUT_PATH%" "%DOWNLOAD_URL%"

if %ERRORLEVEL% equ 0 (
    echo.
    echo   [OK] 下载完成：%OUTPUT_PATH%
    echo   现在可以运行：mvn spring-boot:run
) else (
    echo.
    echo   [错误] 下载失败，请检查网络连接。
    del /f "%OUTPUT_PATH%" 2>nul
    exit /b 1
)
