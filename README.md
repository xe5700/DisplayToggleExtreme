# DisplayToggle Extreme

利用 Shizuku 权限在 Android 上关闭/开启屏幕，关屏后设备保持待机状态。支持**折叠屏/双屏手机**的白名单功能。可作为 **Tasker 插件**使用。

基于 [scrcpy](https://github.com/Genymobile/scrcpy) 提取的 `SurfaceControl.setDisplayPowerMode` 反射调用方法。

## 功能

- **屏幕开关** — 关屏后设备仍保持运行（WiFi、音乐、后台任务不中断）
- **折叠屏白名单** — 关屏时可选择跳过某些 display ID（如三星 Z Flip 4 外屏保持点亮，内屏关闭）
- **Tasker 插件** — 原生 Tasker 插件协议，可在 Tasker 动作中直接配置开关模式和白名单
- **Shizuku 授权** — 无需 root，通过 Shizuku 获得系统级权限
- **独立 DEX** — 也可直接配合 ADB shell 或 root 环境使用

## 获取方式

### 直接下载 APK

从 [Releases](../../releases) 页面下载最新版 `DisplayToggleExtreme.apk`。

### 自行编译

**方式一：手动脚本（脱机，推荐）**

```bash
bash build-app.sh
# 产出: build/apk/DisplayToggleExtreme.apk
```

**方式二：Gradle**

```bash
./gradlew assembleDebug
# 产出: app/build/outputs/apk/debug/app-debug.apk
```

依赖：Android SDK（路径见 `build-app.sh` 中 `SDK` 变量）、Java 17。

## 使用方法

### 1. 安装 Shizuku

安装 [Shizuku](https://shizuku.rikka.app/) 并按照其指引启动（需要 root 或 ADB 方式）。

### 2. 安装本应用

```bash
adb install -r build/apk/DisplayToggleExtreme.apk
```

或直接将 APK 传到手机上安装。

### 3. 授权

打开应用 → 点"授权"按钮会跳转到 Shizuku App，在其中为本应用授予权限。

### 4. 在 Tasker 中使用

1. 打开 Tasker，新建任务
2. 添加动作 → 插件 → DisplayToggle Extreme
3. 选择模式：
   - **Screen OFF** — 关闭显示器
   - **Screen ON** — 开启显示器
4. 可选：输入**白名单 display ID**（见下文）
5. 保存，配置触发条件

### 白名单用法

在 Tasker 动作配置的输入框中，填入要**跳过**的 display ID，多个用逗号分隔：

| 输入 | 效果 |
|------|------|
| *(留空)* | 关闭/开启所有屏幕 |
| `1` | 跳过 display 1（如 Z Flip 外屏） |
| `0,2` | 跳过 display 0 和 2 |
| `1,3,5` | 跳过多个副屏 |

> **提示**：主屏通常是 `0`，外屏/副屏通常是 `1`。具体可用 `adb shell dumpsys display` 查看物理显示器列表。

### 独立 DEX 用法

不依赖 Tasker 和 Shizuku，直接通过 ADB 或 root 使用：

```bash
# 关闭所有屏幕
adb shell CLASSPATH=/path/to/DisplayToggle.dex app_process / DisplayToggle 0

# 开启所有屏幕
adb shell CLASSPATH=/path/to/DisplayToggle.dex app_process / DisplayToggle 2

# 关闭屏幕，跳过 display 1（保留外屏）
adb shell CLASSPATH=/path/to/DisplayToggle.dex app_process / DisplayToggle 0 1

# root 用户替换 adb shell 为 su -c
su -c CLASSPATH=/path/DisplayToggle.dex app_process / DisplayToggle 0
```

## 项目结构

```
DisplayToggleExtreme/
├── DisplayToggle.java      # 独立 DEX 源码（已加白名单支持）
├── DisplayToggle.dex       # 预编译 DEX（可直接使用）
├── build-app.sh            # 手动构建脚本（脱机）
├── app/
│   ├── build.gradle.kts    # Gradle 构建配置
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── aidl/           # Shizuku UserService AIDL 接口
│       └── java/com/displaytoggle/extreme/
│           ├── DisplayToggleService.java    # Shizuku 服务（反射调用 SurfaceControl）
│           ├── MainActivity.java            # 主界面（授权 + 测试）
│           ├── EditActivity.java            # Tasker 配置界面
│           └── TaskerPluginReceiver.java    # Tasker FireReceiver
└── libs/                   # Shizuku API JAR（从 AAR 提取）
```

## 工作原理

1. 应用通过 **Shizuku UserService** 在 Shizuku 进程中运行 `DisplayToggleService`
2. 服务使用 Java 反射调用 `android.view.SurfaceControl.setDisplayPowerMode(IBinder, int)`
3. Android 14+ 使用 `com.android.server.display.DisplayControl` 枚举所有物理屏
4. 遍历所有显示器，跳过白名单中的 display ID
5. Tasker 通过标准插件协议（`FIRE_SETTING` / `EDIT_SETTING`）与本应用通信

## 许可

GNU General Public License v3.0 — 详见 [LICENSE](LICENSE)。

## 致谢

- [scrcpy](https://github.com/Genymobile/scrcpy) — 原始屏幕开关方法
- [Shizuku](https://shizuku.rikka.app/) — 系统级权限解决方案
- [Extinguish](https://github.com/moatzah/extinguish) — 同类应用，本项目的参考
