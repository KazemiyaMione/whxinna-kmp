<div align="center">
  <img src="docs/icon.png" width="128" alt="whxinna-kmp logo" />
  <h1>住理洗浴 · whxinna-kmp</h1>
  <p>第三方开源住理生活洗浴客户端 · Kotlin Multiplatform + Jetpack Compose (Material 3 Expressive)</p>

  <p>
    <a href="https://github.com/KazemiyaMione/whxinna-kmp/actions/workflows/android-build.yml">
      <img src="https://github.com/KazemiyaMione/whxinna-kmp/actions/workflows/android-build.yml/badge.svg" alt="Android CI" />
    </a>
    <a href="https://github.com/KazemiyaMione/whxinna-kmp/releases/latest">
      <img src="https://img.shields.io/github/v/release/KazemiyaMione/whxinna-kmp?color=38BDF8" alt="Latest Release" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/github/license/KazemiyaMione/whxinna-kmp" alt="MIT License" />
    </a>
  </p>
</div>

---

> **免责声明**：本项目为第三方开源学习项目，与原厂及其关联公司无任何隶属或授权关系。使用前请阅读 [DISCLAIMER.md](DISCLAIMER.md)。

## 功能特性

- **账号与多校区支持**：手机号密码登录（含图形 SVG 验证码自动触发与渲染）、支付宝一键快捷登录（含首次绑定手机号）、学校/项目检索与自由切换。
- **多方式设备查找**：支持楼栋 → 楼层 → 房间级联检索、按设备 ID / MAC 直查、以及近场 BLE 蓝牙扫描。
- **常用设备绑定**：支持在首页固定常用淋浴设备，一键直达控制页，并实时展示设备状态与进行中订单。
- **4G/GPRS 与 BLE 洗浴控制**：
  - 自动识别双模/单模设备（网络优先，纯蓝牙设备自动走 GATT 握手与启停指令）。
  - 实时 3 秒订单轮询、10 秒空闲设备状态刷新、MM:SS 计时器与结构化设备运行日志时间线。
  - 支持多通道失败回退重试与异常强制结束结算，应用重启后自动恢复进行中订单。
- **钱包、充值与绑定（整合于「我的」）**：
  - 真实余额、赠送金与代金券汇总，原生支付宝 SDK 充值与待支付订单续付。
  - 支付宝免密代扣签约跳转、支付宝收款账号绑定、第三方授权管理、住理云卡/实体卡管理、近 30 天消费记录。
- **Material 3 Expressive UI**：6 套主题配色、浅色/深色/跟随系统、Android 12+ 动态取色、3 套圆角风格，以及内置远程版本更新检测。

## 项目架构

```text
whxinna-kmp/
├── shared/                      # Kotlin Multiplatform 协议与领域层 (Android + JVM)
│   └── src/commonMain/kotlin/com/whxinna/kmp/
│       ├── config/              # RemoteConfig / RemoteConfigClient (版本更新与云控)
│       ├── crypto/              # WhxinnaSigner (MD5 签名、base64_<k> 编码、响应验签)
│       ├── model/               # 完整领域模型与供水时段 / process_log 解析
│       ├── network/             # WhxinnaApi (Ktor 客户端)
│       └── repository/          # WhxinnaRepository / RealWhxinnaRepository
├── androidApp/                  # Jetpack Compose + Material 3 Expressive Android 客户端
│   └── src/main/kotlin/com/whxinna/app/
│       ├── ble/                 # WhxinnaBleManager (GATT 0xFF12/0xFF01/0xFF02)
│       ├── data/                # AndroidSessionStore (本地持久化)
│       ├── pay/                 # AlipayLauncher (原生 SDK) & AlipayHelper
│       ├── ui/                  # 4-Tab 导航 (首页/找设备/洗浴/我的) 与 Expressive 主题系统
│       └── viewmodel/           # WhxinnaViewModel (状态机、轮询与业务逻辑)
├── remote-config.json           # 远程版本更新与公告配置
└── .github/workflows/           # GitHub Actions CI & Tag 自动构建 Release APK
```

## 本地构建

环境要求：JDK 21、Android SDK (compileSdk 35, minSdk 24)。

```bash
# 运行共享模块 JVM 单元测试
./gradlew :shared:jvmTest

# 构建 Debug APK
./gradlew :androidApp:assembleDebug

# 构建 Release APK
./gradlew :androidApp:assembleRelease
```

## 应用图标

`docs/icon.png` 与 Android 各密度 `mipmap-*/ic_launcher*.png`、自适应图标前景均由同一张源图生成：

```bash
python tools/generate_icons.py            # 默认读取 tools/logo_src.jpg
# 或 python tools/generate_icons.py docs/icon-source.png
```

## 关于与开源

「我的」页内置版本信息、GitHub 仓库入口、检查更新、MIT 许可证与免责声明：

![关于与开源](docs/about-preview.png)

## 版本更新与远程配置

- 应用内「我的 → 关于与开源 → 检查更新」会拉取仓库根目录的 `remote-config.json`
  （依次尝试 jsDelivr / GitHub Raw / 镜像源），对比 `latestVersionCode` 与本地 `versionCode`。
- 有新版本时展示更新日志与下载入口；`remote-config.json` 还支持公告（announcement）与停止服务开关（killSwitch）。
- **不需要手动改版本**：推送 `v*` 标签后，CI 会自动把上述版本信息写回 `remote-config.json` 并提交到默认分支。

## 发版流程（GitHub Actions）

推送 `v*` 标签（如 `v1.0.0`）即可自动：

1. 运行 `:shared:jvmTest` 单元测试；
2. 编译 `whxinna-kmp-v1.0.0-release.apk`；
3. 创建 GitHub Release 并上传 APK；
4. 自动同步 `remote-config.json` 的 `latestVersionCode/latestVersionName/downloadUrl/changelog`，让已安装客户端检测到更新。

```bash
git tag v1.0.0
git push origin v1.0.0
```

版本号规则：`vMAJOR.MINOR.PATCH` → `versionCode = MAJOR*10000 + MINOR*100 + PATCH`（例如 `v1.2.3` → `10203`）。

如需使用正式签名证书，可在仓库 **Settings → Secrets and variables → Actions** 中配置：
`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`（未配置时自动回退调试签名，仅适合测试分发）。

## 开源协议

基于 [MIT License](LICENSE) 开源。
