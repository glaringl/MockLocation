# 定位修改器 (Mock Location App)

一款 Android 定位模拟/修改工具，使用 Android 系统原生「模拟位置」功能，**无需 Root 权限**。

> ⚠️ **免责声明**：本应用仅供隐私保护和学习研究使用。使用者需遵守相关法律法规，不得用于违法违规用途。

---

## 功能特点

- 🗺️ **地图选点** — 基于 OpenStreetMap 的交互式地图，点选任意位置
- 🔍 **地点搜索** — 输入地名或地址搜索全球任意位置
- 📍 **一键模拟** — 选中位置后一键开始模拟定位
- ⭐ **地点收藏** — 长按地图添加常用地点收藏
- 🔔 **前台服务** — 持续后台运行，不会被系统杀死
- 🎨 **Material Design** — Material 风格中文界面
- 🌏 **无需 Google 服务** — 地图图块和搜索均不依赖 Google Play 服务

---

## 使用前设置（重要！）

在使用本 App 之前，需要完成以下设置：

### 1. 开启开发者选项
- 进入**设置 → 关于手机**
- 连续快速点击 **「版本号」** 7 次
- 输入锁屏密码确认
- 提示「您已处于开发者模式」

### 2. 设置模拟位置应用
- 进入**设置 → 系统 → 开发者选项**
- 找到 **「选择模拟位置信息应用」**
- 选择 **「定位修改器」**

### 3. 开始使用
- 打开定位修改器 App
- 在地图上点选位置，或使用搜索功能
- 点击「开始模拟」
- 打开其他 App（地图、微信等）验证定位是否修改成功

---

## 验证定位是否修改成功

1. 打开高德地图 / 百度地图 / Google 地图
2. 查看当前位置是否显示为你设置的位置
3. 也可以打开微信「附近的人」等功能验证

---

## 构建和安装

### 环境要求
- Android Studio Hedgehog (2023.1.1) 或更高版本
- Android SDK 34
- JDK 17
- Kotlin 1.9.20

### 用 Android Studio 构建

```bash
# 1. 用 Android Studio 打开 MockLocation 目录
# 2. 等待 Gradle 同步完成
# 3. 连接手机，开启 USB 调试
# 4. 点击 Run 按钮安装到手机
```

### 命令行构建 APK

```bash
cd MockLocation
./gradlew assembleDebug
# APK 文件: app/build/outputs/apk/debug/app-debug.apk
```

---

## 项目结构

```
MockLocation/
├── app/
│   ├── build.gradle.kts              # App 模块构建配置
│   ├── proguard-rules.pro            # 混淆规则
│   └── src/main/
│       ├── AndroidManifest.xml       # 应用清单（权限声明）
│       ├── java/com/mocklocation/app/
│       │   ├── ui/
│       │   │   ├── MainActivity.kt   # 主界面
│       │   │   └── SearchAdapter.kt  # 搜索结果列表适配器
│       │   ├── service/
│       │   │   ├── MockLocationProvider.kt  # 模拟定位核心引擎
│       │   │   └── MockLocationService.kt   # 前台持久化服务
│       │   ├── data/
│       │   │   └── LocationItem.kt   # 位置数据模型
│       │   └── util/
│       │       ├── LocationSearch.kt  # 地点搜索 (Nominatim API)
│       │       └── FavoriteManager.kt # 收藏管理
│       └── res/
│           ├── layout/
│           │   ├── activity_main.xml      # 主界面布局
│           │   └── item_search_result.xml # 搜索条目布局
│           ├── drawable/
│           │   ├── ic_launcher_foreground.xml  # 启动图标前景
│           │   └── ic_launcher_background.xml  # 启动图标背景
│           ├── mipmap-anydpi-v26/
│           │   └── ic_launcher.xml        # 自适应图标
│           └── values/
│               ├── strings.xml     # 中文字符串
│               ├── colors.xml      # 颜色定义
│               └── themes.xml      # Material 主题
├── build.gradle.kts                 # 根构建配置
├── settings.gradle.kts              # 项目设置
└── gradle.properties                # Gradle 属性
```

---

## 技术说明

### 模拟定位原理

本 App 使用 Android 系统提供的 `LocationManager.addTestProvider()` API：

1. 注册一个测试 GPS 定位提供器
2. 通过 `setTestProviderLocation()` 注入自定义位置坐标
3. 系统将此位置广播给所有请求定位的应用
4. 前台服务确保持续运行，不会被系统回收

### 权限说明

| 权限 | 用途 |
|------|------|
| `ACCESS_MOCK_LOCATION` | 允许注入模拟位置（核心权限） |
| `ACCESS_FINE_LOCATION` | 获取精确位置权限 |
| `INTERNET` | 下载地图图块和搜索地点 |
| `FOREGROUND_SERVICE` | 后台持续运行服务 |

### 使用的开源库

- [OSMDroid](https://github.com/osmdroid/osmdroid) — OpenStreetMap Android 地图组件
- [OkHttp](https://square.github.io/okhttp/) — HTTP 网络请求
- [Gson](https://github.com/google/gson) — JSON 解析
- [AndroidX](https://developer.android.com/jetpack/androidx) — Android Jetpack 组件

---

## 常见问题

**Q: 为什么我的定位没有改变？**
A: 请检查是否已在开发者选项中将本 App 设置为模拟位置应用。

**Q: 卸载后定位还在模拟吗？**
A: 不会。卸载 App 后模拟定位会自动停止。

**Q: 需要 Root 吗？**
A: 不需要。完全基于 Android 原生 API，只需开启开发者选项。

**Q: 停止模拟后，GPS 会恢复正常吗？**
A: 会的。停止模拟或重启手机后，GPS 定位会恢复正常。

**Q: 为什么某些 App 还是获取到真实位置？**
A: 部分 App 可能使用基站/WiFi 定位而非 GPS，或有其他防作弊检测机制。

---

## License

MIT License
