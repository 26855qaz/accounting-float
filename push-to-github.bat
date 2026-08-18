@echo off
chcp 65001 >nul
echo ==========================================
echo   悬浮记账本 - 推送到 GitHub 脚本
echo ==========================================
echo.

REM 检查是否安装了 git
where git >nul 2>nul
if %errorlevel% neq 0 (
    echo 错误：未检测到 Git。
    echo 请先去 https://git-scm.com/download/win 下载安装 Git，
    echo 或者使用网页上传方式（见 PUSH_TO_GITHUB.md）。
    pause
    exit /b 1
)

set /p USERNAME=请输入你的 GitHub 用户名：
set /p REPO=请输入仓库名（默认 accounting-float）：
if "%REPO%"=="" set REPO=accounting-float

echo.
echo 正在初始化 Git 仓库...
git init

echo.
echo 正在添加文件...
git add .

echo.
echo 正在提交...
git commit -m "初始化项目" || (
    echo 提交失败，可能没有任何变更。
    pause
    exit /b 1
)

echo.
echo 正在设置远程仓库...
git branch -M main
git remote remove origin 2>nul
git remote add origin https://github.com/%USERNAME%/%REPO%.git

echo.
echo 正在推送到 GitHub...
git push -u origin main

if %errorlevel% neq 0 (
    echo.
    echo 推送失败，可能原因：
    echo 1. 仓库还没在 GitHub 上创建
    echo 2. 用户名或仓库名填错了
    echo 3. GitHub 需要登录授权
    echo.
    echo 请检查后重试，或使用网页上传方式（见 PUSH_TO_GITHUB.md）。
    pause
    exit /b 1
)

echo.
echo ✅ 推送成功！
echo 请打开 https://github.com/%USERNAME%/%REPO%/actions 查看打包进度。
pause
