# 悬浮记账本

一个支持网页版和 Android 悬浮窗版的个人记账工具。

## 两个版本

### 1. 网页版（`index.html`）

直接在浏览器打开即可使用，适合快速体验和手机浏览器记账。

- 每日预算设置
- 记账增删改查
- 每日固定地铁支出 4 元
- 实时余额提醒
- 银行短信自动记账（手动粘贴短信）
- 每日结算与历史

### 2. Android 悬浮窗版（`android/`）

真正的原生 Android 悬浮窗应用，需要打包成 APK 安装。

- 桌面悬浮窗实时显示余额
- 后台监听银行短信自动记账
- 可拖动悬浮按钮
- 点击查看完整记账面板

构建方式：
- 方式一：本地用 Android Studio 构建（详见 [`android/README.md`](android/README.md)）。
- 方式二：**推荐**——用 GitHub Actions 云端自动打包，不需要安装 Android Studio，直接下载 APK 安装。

## 快速开始

- **在线预览**：https://8b0ba7dc48134bd891fbd1e613e69371.app.workbuddy.link
- **本地打开**：直接双击 `index.html`，或在手机浏览器中打开该文件。
- **Android APK**：
  - 推荐：推到 GitHub，由 `.github/workflows/build-apk.yml` 自动构建，下载 artifact 安装。
  - 备选：按 `android/README.md` 用 Android Studio 构建。

## 数据安全

所有数据默认保存在浏览器 localStorage 或手机本地 SharedPreferences 中，不上传服务器。
