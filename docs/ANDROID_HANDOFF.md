# Android 打包交接清单（需用户完成）

> 自动化分支：`android/capacitor-bootstrap`
> 技术路线：**Taro H5 + Capacitor 6 + Android (WebView)**
> Bundle ID：`com.stickergo.app`（如需修改请告诉我，并执行 `npx cap sync android`）

---

## ✅ 我已经完成

- 新建 `android/capacitor-bootstrap` 分支
- 增加 H5 构建脚本：`npm run build:h5` / `dev:h5`
- 新增 Android 一键脚本：`npm run android:sync` / `android:open` / `android:run`
- 安装并配置：
  - `@tarojs/plugin-platform-h5`、`@tarojs/router`
  - `@capacitor/{core,cli,android,haptics,preferences,status-bar,splash-screen}`
- 修改 [config/index.js](config/index.js)：H5 用 `publicPath: './'`、`router.mode: 'hash'`，并把微信专属的 `lottie-miniprogram` 别名到本地 shim
- 新增 [src/shims/lottie-miniprogram.ts](src/shims/lottie-miniprogram.ts)（H5 下的空实现，CSS 备用动画已覆盖所有场景）
- 新增 [src/utils/platform.ts](src/utils/platform.ts)（平台抽象，后续可平滑接入 Capacitor Haptics）
- 配置 [capacitor.config.ts](capacitor.config.ts)：App 名 / 启动屏 / 状态栏
- `npx cap init` 已完成
- `npx cap add android`（生成 `android/` 原生工程）
- 第一次 `npm run build:h5` 通过 ✅（仅 3 条非阻塞 warning：包体偏大、`webpackExports` 提示）

---

## 🟡 需要你手动确认 / 完成的事项

### A. App 元信息（如需改动告诉我，我可改完再 sync）
- [ ] 应用中文名：**磁贴成长纪**（如需英文名告诉我）
- [ ] Bundle ID：`com.stickergo.app`（建议改成 `com.<你的域名倒序>.stickergo`）
- [ ] 应用版本号：默认 `1.0.0 (versionCode=1)`，发版时再改
- [ ] 最小 Android 版本：默认 `minSdk=22`（Android 5.1），是否需要更低？

### B. 设计资源（你提供，我落到 `android/app/src/main/res`）
- [ ] **App Icon 源图**：1024×1024 PNG，前景 + 透明背景（用于生成 mipmap & 自适应图标）
- [ ] **启动屏图**：建议 2732×2732 PNG，居中放 logo（Capacitor 会自动裁剪）
- [ ] 主题色（当前用 `#eff6ff` 浅紫蓝，与首页一致）
- 工具推荐：装好上面两张后我会跑 `npx @capacitor/assets generate --android`，自动生成全套图标和启动屏

### C. 签名与上架（**纯人工，无法代办**）
- [ ] 生成签名 keystore（命令我可以给，但密码必须你来设）：
  ```bash
  keytool -genkey -v -keystore ~/.android-keystores/stickergo.keystore \
    -alias stickergo -keyalg RSA -keysize 2048 -validity 10000
  ```
- [ ] 妥善保存 keystore 文件 + 密码（**丢了就再也无法更新这个 App**）
- [ ] 如要上 Google Play：
  - 注册 Google Play 开发者账号（$25 一次性）
  - 创建应用、填写商店信息、隐私政策 URL
  - 启用 Play App Signing
- [ ] 国内主流应用市场（华为 / 小米 / OPPO / vivo / 应用宝）各自需要单独注册账号 + 实名认证 + 软件著作权（建议先去 [软著申请](https://www.ccopyright.com.cn) 备案，约 30 天）
- [ ] 隐私政策 URL（应用商店硬性要求）：______________

### D. 本机调试（你来做，第一次需要）
- [ ] **设置 JAVA_HOME**：当前装的是 OpenJDK 20，Capacitor 6 + Gradle 8 官方推荐 **JDK 17**。20 大多能跑，如果 build 报错，最稳的办法是装 17：
  ```bash
  brew install --cask temurin@17
  echo 'export JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home' >> ~/.zshrc
  ```
- [ ] **Android Studio**：打开后 `File → Open` 选择 `<repo>/android` 目录，让 Gradle Sync 完成
- [ ] **接入真机**：手机开启「开发者选项 → USB 调试」，USB 连 Mac，第一次会弹"允许调试吗"
- [ ] 或者用模拟器：Android Studio → Device Manager → Create Device（建议 Pixel 6 / Android 13）
- [ ] 在 Android Studio 点 ▶️ Run（或终端 `npm run android:run`）

### E. 业务决策（影响实现）
- [ ] 是否锁定竖屏？（默认锁竖屏，符合儿童使用场景）
- [ ] 是否启用深色模式？（当前 UI 是浅色玻璃拟态，深色需要额外设计）
- [ ] 数据是否需要云同步？（当前完全本地存储，多端不互通）
- [ ] 是否需要"家长 PIN"替代算术题？（敏感操作的二次验证）
- [ ] 推送通知？（每日提醒打卡 — 需要额外集成）

---

## 🔧 常用命令速查

```bash
# 重新构建 H5 并同步到 Android
npm run android:sync

# 在 Android Studio 中打开工程
npm run android:open

# 直接编译并部署到已连接的设备/模拟器
npm run android:run

# 改了 capacitor.config.ts 或装了新 capacitor 插件后必须执行
npx cap sync android

# 单纯重建 H5（不同步）
npm run build:h5
```

---

## 🐛 常见问题排查

| 现象 | 处理 |
|---|---|
| Gradle sync 失败：`Unsupported class file major version` | JDK 版本太高，按 D 步骤装 JDK 17 |
| WebView 白屏 | 检查 `dist/index.html` 的 script `src` 必须是 `./js/...` 而非 `/js/...`（我们已配 `publicPath: './'`） |
| tabBar 图标不显示 | H5 由 Taro 自己渲染 tabBar，路径已在 `src/app.config.ts` 中，资源会被 webpack 复制到 `dist/assets` |
| 震动无效 | 当前用 `navigator.vibrate`，部分浏览器/WebView 需要 HTTPS + 用户手势触发；如需更稳，告诉我我改成 `@capacitor/haptics` |
| 包体过大警告 | 仅警告，不影响打包；后续如需优化可按需 code-split |

---

## 📝 下一步建议（告诉我后我继续）

1. 你提供 App Icon + 启动屏 → 我跑资源生成
2. 你确认 Bundle ID / App 名是否需要改
3. 你在 Android Studio / 真机上跑一次，反馈是否能进入首页
4. 如出现 WebView 兼容问题，把错误日志贴给我
