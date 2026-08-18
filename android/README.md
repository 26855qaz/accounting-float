# 悬浮记账本 Android 客户端

这是一个原生 Android 壳子，把之前的网页版记账本包在里面，并提供**系统级悬浮窗**和**短信自动识别记账**能力。

## 已实现功能

- 🪟 系统悬浮窗：显示今日可用余额、预算消耗进度，可拖动
- 📲 短信监听：收到银行扣款短信后，下次打开 App 自动识别并记账
- 💾 数据桥接：网页通过 `AndroidBridge` 把数据持久化到原生层，同时同步给悬浮窗
- 🚇 每日固定地铁费用：每天首次打开自动计入 4 元

## 目录说明

```
android/
├── app/src/main/
│   ├── AndroidManifest.xml          # 权限声明（悬浮窗、短信、前台服务）
│   ├── assets/index.html            # 网页版记账本（从上级目录复制）
│   ├── java/com/example/accountingfloat/
│   │   ├── MainActivity.kt          # WebView + JSBridge
│   │   ├── FloatingService.kt       # 悬浮窗服务
│   │   └── SmsReceiver.kt           # 短信接收器
│   └── res/                         # 布局、图标、主题
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## 构建 APK

### 方式一：GitHub Actions 自动打包（推荐，无需 Android Studio）

本项目已配置 GitHub Actions 工作流，上传到 GitHub 后会自动编译出 APK。

1. 把整个 `accounting-float` 文件夹上传到 GitHub 仓库（仓库名任意）。
2. 进入仓库页面 → **Actions** → **Build Android APK**。
3. 等待工作流运行完成（通常 3-5 分钟）。
4. 点击进入最新一次运行记录，滚动到页面底部 **Artifacts**。
5. 下载 `accounting-float-apk` 压缩包，解压后得到 `app-debug.apk`。
6. 把 APK 传到手机安装即可。

> 工作流文件位置：`.github/workflows/build-apk.yml`

### 方式二：Android Studio（本地调试）

1. 安装 [Android Studio](https://developer.android.com/studio)（建议 Hedgehog 或更新版本）。
2. 打开 `accounting-float/android` 文件夹。
3. 首次打开会自动下载 Gradle 和依赖，稍等片刻。
4. 用 USB 连接手机，开启“开发者选项 → USB 调试”。
5. 点击工具栏的 **Run ▶** 按钮，选择你的手机即可安装调试。
6. 打包release：
   - Build → Generate Signed Bundle / APK → APK
   - 创建或选择一个签名密钥
   - 生成后 APK 路径：`app/release/app-release.apk`

### 方式三：命令行（需已安装 Android SDK）

```bash
cd accounting-float/android
gradle assembleDebug
# APK 输出：app/build/outputs/apk/debug/app-debug.apk
```

## 首次使用授权

安装后第一次打开会请求两个权限：

1. **显示在其他应用上层**：用于显示桌面悬浮窗。必须到系统设置里开启。
2. **短信权限**：用于自动读取银行扣款短信记账。可选，不同意就手动记账。

> 国产 ROM（小米、华为、OPPO、vivo 等）可能还需要在“权限管理”或“自启动管理”里允许本应用后台运行和显示悬浮窗，否则锁屏或杀后台后悬浮窗会消失。

## 网页与原生通信

网页端通过全局对象 `AndroidBridge` 调用原生能力：

| 方法 | 说明 |
|------|------|
| `AndroidBridge.saveData(json)` | 保存记账数据到原生 SharedPreferences |
| `AndroidBridge.loadData()` | 读取原生保存的记账数据 |
| `AndroidBridge.showToast(msg)` | 显示原生 Toast |
| `AndroidBridge.openMainWindow()` | 从悬浮窗打开主界面 |

原生端通过 `window.receiveSmsFromAndroid({body: "短信内容"})` 向网页推送短信。

## 更新网页内容

如果你修改了上级目录的 `index.html`，需要重新复制到 Android 资源目录：

```bash
cp ../index.html app/src/main/assets/index.html
```

## 注意事项

- iPhone 不支持系统级悬浮窗，此项目仅适用于 Android。
- Android 13+ 的短信接收静态广播限制较多，建议保持 App 在后台或设置为“允许自启动”。
- 短信识别基于关键词和正则，复杂格式可能识别失败，可手动记账。
