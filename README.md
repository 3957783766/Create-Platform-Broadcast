# Station Broadcast（车站广播）v1.0.0

Minecraft 1.21.1 / NeoForge 21.1.x 模组，模组 ID：`stationbroadcast`。

放置“车站广播喇叭”方块后，右键打开广播终端：可编辑多行中文广播文本、停顿标签、广播半径、音量、语速、提示音开关与红石触发开关。保存后配置写入方块实体 NBT；手动点击“试听/播报”或红石信号上升沿触发时，服务端计算半径内在线玩家并通过自定义网络包下发广播内容，各客户端播放提示音并调用 **Windows 本地中文语音（SAPI / System.Speech，优先 Microsoft Huihui Desktop）** 朗读。不联网、不下载任何语音模型，不使用 Hugging Face / Piper。

## 目录结构

```
StationBroadcastMod\
├─ Source\                     源码与完整 Gradle 工程
│  ├─ build.gradle
│  ├─ settings.gradle
│  ├─ gradle.properties
│  ├─ gradlew / gradlew.bat
│  ├─ gradle\wrapper\
│  ├─ compile-stubs\           仅编译期使用的访问放宽桩类（不会打进 jar）
│  ├─ libs\                    离线编译依赖（NeoForge/Minecraft 1.21.1 及第三方库）
│  └─ src\main\
│     ├─ java\com\stationbroadcast\
│     └─ resources\            资源、语言文件、模型、材质、配方、战利品表、mods.toml
└─ Built\
   └─ stationbroadcast-1.0.0.jar   编译产物（可直接放入 mods）
```

## 环境要求

- Windows 10/11 或 Windows Server 2025（客户端需为 Windows 才能使用本地 TTS）
- JDK 21（`JAVA_HOME` 指向 JDK 21，`java -version` 应为 21.x）
- Minecraft 1.21.1 + NeoForge 21.1.x（开发与测试使用 NeoForge 21.1.268）
- 可选：Create 6.0.x（已在服务端与 Create 6.0.10 共同启动验证）
- 构建首次运行需要联网从中国镜像下载 Gradle 8.10.2（腾讯云镜像），之后可离线重复构建；编译依赖已全部内置于 `Source\libs`，无需下载 Maven 依赖

## 构建

在 `Source` 目录执行：

```bat
cd /d C:\Users\Administrator\Desktop\StationBroadcastMod\Source
gradlew.bat build
```

Git Bash 下可使用 `./gradlew build`。

构建成功后会自动把 jar 复制到 `..\Built\stationbroadcast-1.0.0.jar`，同时保留 `Source\build\libs\stationbroadcast-1.0.0.jar`。

## 安装到服务端与客户端

1. 服务端：把 `C:\Users\Administrator\Desktop\StationBroadcastMod\Built\stationbroadcast-1.0.0.jar` 复制到服务端游戏目录的 `mods\` 文件夹。
2. 客户端：把**同一个** jar 复制到客户端启动器中该 NeoForge 1.21.1 实例的 `mods\` 文件夹（官方启动器通常为 `%APPDATA%\.minecraft\versions\<版本名>\mods`，第三方启动器为其对应版本目录下的 `mods`）。
3. 服务端与客户端都需要安装 NeoForge 21.1.x 与 Java 21。若与其他模组（如 Create 6.0.x）联机，服务端和客户端应保持模组一致。
4. 启动服务端与客户端进入同一世界/服务器。单人游戏同样内置服务端逻辑，可直接测试。

## 使用方法

1. 获取方块：管理员执行 `/give @s stationbroadcast:station_speaker`，或按配方合成：铁锭/红石/音符盒按“铁 红 铁 / 铁 音符盒 铁 / 铁 红 铁”摆放。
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

- `gradlew.bat build` 经腾讯云 Gradle 镜像下载并构建成功。
- 逻辑单元测试 95 项断言全部通过：停顿标签（整数/小数/全角冒号/大小写/多标签/上限）、配置默认值/半径/音量/语速钳制/文本清洗/NBT 读写、提示音波形时长与格式、TTS 语速映射。
- 实际 TTS 调用测试：识别并使用 `Microsoft Huihui Desktop`，中文朗读成功，耗时约 4 秒；空文本优雅失败；2.0x 语速成功。
- 提示音测试：默认合成叮咚 840ms、嘟 300ms；自定义 `start.wav`（1200ms）生效；损坏的 `end.wav` 回退为 300ms；音量 0 静音。
- 专用服务端启动测试：单独加载本模组成功，与 Create 6.0.10（含 Flywheel 1.0.6、Ponder 1.0.82）共同加载成功，日志显示模组列表完整、无本模组报错，正常停止退出码 0。
- 说明：受限于自动化环境，未在真实图形客户端内手动点击 GUI/试听进行交互验证；客户端逻辑、TTS 与音频播放通过独立调用与单元测试验证。

## 常见问题

- 客户端没有声音：确认客户端运行在 Windows；检查 `logs/latest.log` 是否有 `VOICE=`；确认客户端游戏音量未静音；服务器不会代替客户端发声。
- 玩家收不到广播：只有半径内的在线玩家会收到；确认玩家在半径内且未屏蔽模组网络通道。
- 非 OP 无法保存/触发：请让 OP 在 GUI 中打开“允许非 OP 操作”。
- 自定义 WAV 不生效：检查路径为运行目录下 `config\stationbroadcast\start.wav` / `end.wav`，且为可解码的 PCM WAV；损坏文件会自动回退。

## 许可

MIT，见 `LICENSE`。
