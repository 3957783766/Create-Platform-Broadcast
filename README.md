# Create: Platform Broadcast（车站广播）v1.0.2

Minecraft 1.21.1 / NeoForge 21.1.x 模组，发布名称：**Create: Platform Broadcast**，内部模组 ID：`stationbroadcast`（保持不变以兼容 v1.0.0 / v1.0.1 旧存档中的方块）。

放置“车站广播喇叭”方块后，右键打开广播终端：可编辑多行中文广播文本、停顿标签、广播半径、音量、语速、提示音开关与红石触发开关。保存后配置写入方块实体 NBT；手动点击“试听/播报”或红石信号上升沿触发时，服务端计算半径内在线玩家并通过自定义网络包下发广播内容，各客户端播放提示音并调用 **Windows 本地中文语音（SAPI / System.Speech，优先 Microsoft Huihui Desktop）** 朗读。不联网、不下载任何语音模型，不使用 Hugging Face / Piper。
使用Windows自带的讲述人

v1.0.1 新增对 **Create Aeronautics（机械动力：航空学）/ Sable** 移动子世界（飞艇、飞机等载具结构）的可选兼容。

v1.0.2 启用新名称 **Create: Platform Broadcast** 与模组图标，并将“车站广播喇叭”加入创造模式物品栏（红石方块、功能方块标签页，创造模式搜索也可找到）；同时保留内部 mod id `stationbroadcast`，旧存档无需迁移。

## 目录结构

```
StationBroadcastMod\
├─ Source\                     源码与完整 Gradle 工程
│  ├─ build.gradle
│  ├─ settings.gradle
│  ├─ gradle.properties
│  ├─ gradlew / gradlew.bat
│  ├─ gradle\wrapper\
│  ├─ compile-stubs\           仅编译期使用的存根（访问放宽桩类 + Sable API 桩），不会打进 jar
│  ├─ libs\                    离线编译依赖（NeoForge/Minecraft 1.21.1 及第三方库）
│  └─ src\main\
│     ├─ java\com\stationbroadcast\
│     └─ resources\            资源、语言文件、模型、材质、配方、战利品表、icon.png、mods.toml
├─ Assets\                     图标源文件（create-platform-broadcast-icon-v1*.png 等）
└─ Built\
   └─ createplatformbroadcast-1.0.2.jar   编译产物（可直接放入 mods）
```

## 环境要求

- Windows 10/11（客户端需为 Windows 才能使用本地 TTS）
- JDK 21（`JAVA_HOME` 指向 JDK 21，`java -version` 应为 21.x）
- Minecraft 1.21.1 + NeoForge 21.1.x（开发与测试使用 NeoForge 21.1.268）
- 可选：Create 6.0.x（已在服务端与 Create 6.0.10 共同启动验证）
- 可选兼容：Create Aeronautics 1.3.x（内置依赖 Sable 2.0.x）——不安装也可正常运行本模组
- 构建首次运行需要联网从中国镜像下载 Gradle 8.10.2（腾讯云镜像），之后可离线重复构建；编译依赖已全部内置于 `Source\libs`，无需下载 Maven 依赖

## 构建

在 `Source` 目录执行：

```bat
cd /d C:\Users\Administrator\Desktop\StationBroadcastMod\Source
gradlew.bat build
```

Git Bash 下可使用 `./gradlew build`。

构建成功后会自动把 jar 复制到 `..\Built\createplatformbroadcast-1.0.2.jar`（并清理 `Built` 中旧版本的 `stationbroadcast-*.jar` / `createplatformbroadcast-*.jar`），同时保留 `Source\build\libs\createplatformbroadcast-1.0.2.jar`。

## 安装到服务端与客户端

1. 服务端：把 `C:\Users\Administrator\Desktop\StationBroadcastMod\Built\createplatformbroadcast-1.0.2.jar` 复制到服务端游戏目录的 `mods\` 文件夹（如之前装有 `stationbroadcast-1.0.1.jar`，请先移除旧 jar）。
2. 客户端：把**同一个** jar 复制到客户端启动器中该 NeoForge 1.21.1 实例的 `mods\` 文件夹（启动器通常为 `%APPDATA%\.minecraft\versions\<版本名>\mods`，第三方启动器为其对应版本目录下的 `mods`）。
3. 服务端与客户端都需要安装 NeoForge 21.1.x 与 Java 21。若与其他模组（如 Create 6.0.x、Create Aeronautics / Sable）联机，服务端和客户端应保持模组一致。
4. 启动服务端与客户端进入同一世界/服务器。单人游戏同样内置服务端逻辑，可直接测试。

## 使用方法

1. 获取方块：创造模式可在“红石方块”或“功能方块”标签页（或直接搜索“广播”）找到“车站广播喇叭”；也可用 `/give @s stationbroadcast:station_speaker`，或按配方合成：铁锭/红石/音符盒按“铁 红 铁 / 铁 音符盒 铁 / 铁 红 铁”摆放。
2. 放置后右键打开“车站广播终端”：
   - **广播内容**：支持多行中文正文；用 `[s:2]` 表示停顿 2 秒，支持小数（如 `[s:0.5]`），也支持全角冒号 `[s：1.5]` 与大小写 `S`；换行在朗读时作为自然停顿处理。
   - **广播半径**：16 / 32 / 64 / 128 格循环切换。
   - **音量**：0–100。
   - **语速**：0.5x–2.0x。
   - **开关**：开头提示音、结束提示音、红石上升沿触发、允许非 OP 操作。
   - **保存**：校验并写入方块实体 NBT，同时在服务端向附近玩家同步最新配置。
   - **试听/播报**：立即向半径内玩家触发一次广播。
   - **关闭**：退出界面（未保存的修改不生效）。
3. 红石触发：开启“红石上升沿触发”后，给喇叭提供红石信号（拉杆、按钮、红石块等由无信号变为有信号）即触发一次，持续信号不会重复触发；带 10 tick 冷却。
4. 权限：默认“允许非 OP 操作”为开，任何玩家在 64 格内可打开并操作；管理员可在 GUI 中关闭该开关，此时需要权限等级 2（OP）才能保存/触发。红石触发由方块自身逻辑执行，不要求玩家在线或 OP。

## 与 Create Aeronautics / Sable 的兼容（v1.0.1 新增）

- 本模组对 Sable 是**可选依赖**（`neoforge.mods.toml` 中声明为 optional，排序 AFTER），未安装 Sable / Create Aeronautics 时行为与 1.0.0 完全一致。
- 在 Sable 子世界（例如 Create Aeronautics 飞艇、飞机等移动载具）上，方块的 `BlockPos` 位于子世界的绘图坐标（plot 坐标，数值很大）；本模组通过 `Sable.HELPER.projectOutOfSubLevel(level, Vec3)` 将喇叭方块中心投影为真实世界坐标，用于：
  - 广播半径内玩家判定（`BroadcastManager.trigger`）
  - 64 格使用/保存距离判定（`getAccessibleSpeaker`、`StationSpeakerMenu.stillValid`）
  - 保存配置后向附近玩家同步（`BroadcastManager.handleSave`）
- 方块实体访问、右键交互、GUI 打开、配置保存、红石信号检测与方块实体 Tick 均使用子世界方块自身坐标，已通过服务端加载/装配子世界验证可在绘图坐标下正常工作。
- 已验证版本：Create 6.0.10 + Create Aeronautics bundled 1.3.3 + Sable 2.0.7（NeoForge 21.1.268）。
- 说明：Create Railways Navigator（铁路导航）未做专门联动/集成，本模组不依赖它；同时安装不影响正常使用。

## 版本更新

- **v1.0.2**：发布名称改为 **Create: Platform Broadcast**；新增 Create 风格蓝图方块图标（`src/main/resources/icon.png`，`mods.toml` 中 `logoFile` 引用）；将车站广播喇叭加入创造模式物品栏（红石方块、功能方块标签页）；英文界面文字同步为 Platform Broadcast；内部 mod id 仍为 `stationbroadcast`，旧存档兼容。
- **v1.0.1**：新增 Create Aeronautics / Sable 移动子世界兼容；可选依赖声明；使用 `Sable.HELPER.projectOutOfSubLevel` 进行世界坐标投影。
- **v1.0.0**：首个版本，车站广播喇叭方块、广播终端 GUI、本地 Windows 中文 TTS、提示音、网络同步与红石触发。

## 提示音

- 开头提示音（叮咚）在朗读前播放，结束后等待约 1 秒再开始朗读；朗读结束后播放结束提示音（嘟）。
- 自定义 WAV：将 `start.wav` / `end.wav` 放入游戏运行目录下的 `config\stationbroadcast\`（服务端与客户端各自读取本地文件；客户端朗读与提示音均在客户端播放）。
- 若文件不存在或损坏，自动回退为 Java 合成提示音（双音“叮咚”840ms、单音“嘟”300ms），不会崩溃。
- 支持 PCM WAV；建议 44.1kHz 16-bit 单声道或立体声。

## 语音（TTS）说明

- 客户端通过 PowerShell 调用 `System.Speech.Synthesis.SpeechSynthesizer`，不联网、不下载模型。
- 音色优先级：`Microsoft Huihui Desktop` → 其他中文音色（Huihui/Yaoyao/Kangkang/Tracy/Danny 等）→ 系统任意中文音色 → 默认音色。
- 若客户端不是 Windows、缺少 PowerShell/System.Speech、没有可用音色或合成失败：自动降级为聊天栏文字显示 + 日志记录，不会导致游戏崩溃。
- 客户端日志（`logs/latest.log`）中可见 `VOICE=...` 信息，用于确认实际使用的音色。
- 音量映射到系统 TTS 音量，语速 0.5x–2.0x 映射到 System.Speech 语速参数。

## 网络与数据

- 配置保存在方块实体 NBT（`text`、`radius`、`volume`、`speed`、`playStart`、`playEnd`、`redstoneEnabled`、`allowNonOp`），重新加载世界/区块后保留；破坏方块会正常掉落自身。
- 网络负载（NeoForge Payload）：`broadcast`、`sync_config`（S2C）、`save_config`、`trigger`（C2S），注册于 `ModNetwork`。
- 广播文本最长 512 字符，服务端与客户端均做清洗；停顿单次上限 30 秒、总停顿上限 120 秒。

## 测试记录（本机完成）

- `gradlew.bat build` 构建成功；`Built` 中仅保留 `createplatformbroadcast-1.0.2.jar`，jar 内含 `icon.png`、`SableCompat`，`mods.toml` 显示名称为 `Create: Platform Broadcast`，未打包任何编译桩类。
- 逻辑单元测试 91 项核心断言全部通过（广播脚本停顿解析、配置默认值/半径/音量/语速钳制/文本清洗/NBT 读写、提示音波形时长与格式、TTS 语速映射）；提示音与真实 TTS 测试（`Microsoft Huihui Desktop`、自定义 WAV、损坏回退等）在 1.0.0 已通过，本版本未改动相关代码。
- 1.0.2 专用服务端启动测试（安装 Create 6.0.10 + Create Aeronautics bundled 1.3.3 + Sable 2.0.7）：模组列表显示 `Create: Platform Broadcast 1.0.2 (stationbroadcast)`，无本模组报错，正常停止退出码 0。
- 1.0.2 创造模式物品栏修复：通过 `BuildCreativeModeTabContentsEvent` 将 `stationbroadcast:station_speaker` 加入 `REDSTONE_BLOCKS` 与 `FUNCTIONAL_BLOCKS` 标签页（已核对 NeoForge AccessTransformer 在运行时放宽这两个字段，并检查编译字节码）；图标 `icon.png` 已打入 jar 并由 `mods.toml` 的 `logoFile` 引用。
- 1.0.1 专用服务端启动测试（安装 Create 6.0.10 + Create Aeronautics bundled 1.3.3 + Sable 2.0.7）：模组列表完整（Create 6.0.10、Create Aeronautics 1.3.3、Sable 2.0.7、Station Broadcast 1.0.1 等），无本模组报错，正常停止退出码 0。
- 1.0.1 Sable 子世界兼容实测（服务端控制台装配 26 个方块含本模组喇叭的子世界）：
  - 子世界方块绘图坐标为约 `(20481032, 129, 20481032)`，`level.isLoaded` 为 true、`level.getBlockEntity` 可正常取得喇叭方块实体。
  - 生产代码 `BroadcastManager.speakerWorldPosition` 投影结果为 `(10.50, -58.50, 10.50)`，与 `SubLevel.logicalPose().transformPosition` 完全一致（误差 0.0），证明移动/下落中的子世界坐标可正确换算到真实世界。
  - 在子世界内喇叭旁放置红石块后，`hasNeighborSignal` 为 true，方块实体 Tick 检测到上升沿并触发广播，日志输出 `Broadcast triggered at 20481032, 129, 20481032 ... radius=32`，无异常。
- 1.0.1 无 Sable 独立运行测试：仅安装本模组 + NeoForge，全新世界放置喇叭与红石块，红石上升沿触发广播成功，无类缺失/链接错误。
- 说明：受限于自动化环境，未在真实图形客户端内手动点击创造物品栏/GUI/试听进行交互验证；客户端逻辑、TTS 与音频播放通过独立调用与单元测试验证，物品栏注册逻辑与字节码已检查，子世界服务端逻辑通过专用服务端命令与探针实测验证。

## 常见问题

- 客户端没有声音：确认客户端运行在 Windows；检查 `logs/latest.log` 是否有 `VOICE=`；确认客户端游戏音量未静音；服务器不会代替客户端发声。
- 玩家收不到广播：只有半径内的在线玩家会收到；确认玩家在半径内且未屏蔽模组网络通道。若喇叭安装在 Create Aeronautics 载具上，广播半径以载具在真实世界中的位置计算，请确认玩家位于载具实际位置附近。
- 飞艇/载具上的喇叭无法打开或提示太远：确认服务端与客户端均安装了兼容版本的 Sable（Create Aeronautics 已内置）；若载具已被拆解或子世界未加载，方块实体不可用。另请确认玩家距离载具真实位置不超过 64 格。
- 非 OP 无法保存/触发：请让 OP 在 GUI 中打开“允许非 OP 操作”。
- 自定义 WAV 不生效：检查路径为运行目录下 `config\stationbroadcast\start.wav` / `end.wav`，且为可解码的 PCM WAV；损坏文件会自动回退。

## 许可

MIT，见 `LICENSE`。
