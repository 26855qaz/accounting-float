# 上传项目到 GitHub 并自动打包 APK

## 方法一：网页直接上传（不需要安装 Git，推荐新手）

### 第 1 步：注册/登录 GitHub

打开 https://github.com ，登录你的账号。没有账号就点 **Sign up** 注册一个。

### 第 2 步：创建新仓库

1. 点击右上角 **+** 号 → **New repository**
2. **Repository name** 填：`accounting-float`
3. **Description** 可填：`手机悬浮记账本`
4. 选择 **Public**（公开，免费）
5. **不要勾选** "Add a README file"，因为项目里已经有 README 了
6. 点击最下方 **Create repository**

### 第 3 步：上传文件

创建仓库后，页面会跳转到类似 `https://github.com/你的用户名/accounting-float` 的页面。

1. 点击 **uploading an existing file** 链接（或页面中间的 "uploading an existing file"）
2. 打开你电脑上的文件夹：`C:\Users\Admin\WorkBuddy\2026-08-18-11-46-16\accounting-float`
3. 把里面的所有文件和文件夹全选（包括 `.github`、`.gitignore`、`android`、`index.html`、`README.md` 等）
4. 拖到 GitHub 网页的虚线框里
5. 等待上传完成
6. 页面下方 **Commit changes** 处填写提交说明，例如：`初始化项目`
7. 点击 **Commit changes**

> 注意：Windows 下 `.github` 文件夹默认是隐藏的，上传时看不到但会被包含进去。如果担心漏掉，可以检查上传列表里是否有 `.github/workflows/build-apk.yml`。

### 第 4 步：等待自动打包

1. 上传完成后，点击仓库顶部菜单的 **Actions**
2. 你会看到 **Build Android APK** 工作流正在运行（黄色圆圈）
3. 等待 3-5 分钟，直到变成绿色对勾 ✅
4. 点击这一次运行记录
5. 滚动到页面底部 **Artifacts** 区域
6. 下载 `accounting-float-apk`
7. 解压下载的 zip，得到 `app-debug.apk`

### 第 5 步：安装到手机

把 `app-debug.apk` 传到手机（微信文件传输助手、QQ、邮件都可以），在手机上点击安装即可。

---

## 方法二：用 Git 命令上传（适合有 Git 基础的用户）

如果你电脑装了 Git，可以双击运行项目根目录的 `push-to-github.bat`，或者在命令行执行：

```bash
cd "C:\Users\Admin\WorkBuddy\2026-08-18-11-46-16\accounting-float"
git init
git add .
git commit -m "初始化项目"
git branch -M main
git remote add origin https://github.com/你的用户名/accounting-float.git
git push -u origin main
```

---

## 常见问题

**Q：为什么下载的 APK 安装不了？**
A：Debug APK 需要允许“安装未知应用”。点击安装时按提示去设置里开启即可。

**Q：Actions 运行失败怎么办？**
A：进入失败的运行记录，点击左侧 **Build Android APK** → 展开日志，把错误信息截图发给我。

**Q：以后修改了代码怎么重新打包？**
A：直接在 GitHub 网页上传覆盖修改的文件，Actions 会自动重新运行。
