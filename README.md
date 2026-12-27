# Create: Platform Broadcast（车站广播）v1.0.4.2

Minecraft 1.21.1 / NeoForge 21.1.x 模组，发布名称：**Create: Platform Broadcast**，内部模组 ID：`stationbroadcast`（保持不变以兼容 v1.0.0 / v1.0.1 / v1.0.2 旧存档中的方块）。

放置“车站广播喇叭”方块后，右键打开广播终端：可编辑多行中文广播文本、停顿标签、广播半径、音量、语速、提示音开关与红石触发开关。保存后配置写入方块实体 NBT；手动点击“试听/播报”或红石信号上升沿触发时，服务端计算半径内在线玩家并通过自定义网络包下发广播内容，各客户端播放提示音并调用 **Windows 本地中文语音（SAPI / System.Speech，优先 Microsoft Huihui Desktop）** 朗读。不联网、不下载任何语音模型，不使用 Hugging Face / Piper。

## 版本亮点

- **v1.0.1**：新增对 **Create Aeronautics（机械动力：航空学）/ Sable** 移动子世界（飞艇、飞机等载具结构）的可选兼容。
- **v1.0.2**：启用新名称 **Create: Platform Broadcast** 与模组图标，内部 mod id 保持 `stationbroadcast`。
- **v1.0.4.2**：修复“自动”页顶部控件点不动的问题。原版 `MultiLineEditBox` 的 `mouseClicked` 先判断文本框区域、后判断 `visible/active`，导致手动页隐藏后不可见的文本框仍会吞掉自动页第一、二行（自动播报开关、绑定车站、提前开始/停止秒数滑块）的鼠标点击；现改用手动页专用的 `PageMultiLineEditBox` 子类，在隐藏或禁用时直接返回不处理鼠标事件。其余功能与 v1.0.4.1 相同。
- **v1.0.4.1**：修复 v1.0.4 在客户端打开创造模式物品栏时，因编译期存根把 `CreativeModeTab.Output` 误声明为类而实际运行时为接口，导致 `IncompatibleClassChangeError` 崩溃的问题（已修正存根为接口并核对字节码为 `invokeinterface`）；其余功能与 v1.0.4 相同。
- **v1.0.4**（含原计划 v1.0.3 的独立标签页需求；v1.0.4 存在创造物品栏崩溃问题、v1.0.4.1 存在自动页点击问题，均建议使用 v1.0.4.2）：
  - “车站广播喇叭”现在位于独立的创造模式标签页 **“平台广播 / Platform Broadcast”**，不再混入原版红石/功能标签页。
  - 新增广播终端 **“自动”** 页：联动 **Create Railways Navigator（机械动力：铁路导航，简称 CRN）**，绑定车站后自动根据后续车次播报开始检票、停止检票、取消、到达等信息。
  - 新增 **“模板”** 页与 **“过滤”** 页：自定义各类播报模板与占位符、按线路/车次/站台过滤、晚点与取消/到达播报开关、自动播报半径/音量/语速、提前秒数、重复间隔等。
  - 自动播报状态持久化到方块实体 NBT，重载区块/重启服务器不会重复刷屏；CRN 为**可选依赖**，未安装时手动广播与红石触发完全正常。

## 目录结构

```
StationBroadcastMod\
├─ Source\                     源码与完整 Gradle 工程
│  ├─ build.gradle
│  ├─ settings.gradle
│  ├─ gradle.properties
│  ├─ gradlew / gradlew.bat
│  ├─ gradle\wrapper\
│  ├─ compile-stubs\           仅编译期使用的存根（访问放宽桩类 + Sable / CRN API 桩），不会打进 jar
│  ├─ libs\                    离线编译依赖（NeoForge/Minecraft 1.21.1 及第三方库）
│  └─ src\main\
│     ├─ java\com\stationbroadcast\
│     └─ resources\            资源、语言文件、模型、材质、配方、战利品表、icon.png、mods.toml
├─ Assets\                     图标源文件（create-platform-broadcast-icon-v1*.png 等）
└─ Built\
   └─ createplatformbroadcast-1.0.4.2.jar   编译产物（可直接放入 mods）
```

## 环境要求

- Windows 10/11（客户端需为 Windows 才能使用本地 TTS）
- JDK 21（`JAVA_HOME` 指向 JDK 21，`java -version` 应为 21.x）
- Minecraft 1.21.1 + NeoForge 21.1.x（开发与测试使用 NeoForge 21.1.268）
- 可选：Create 6.0.x（已在服务端与 Create 6.0.10 共同启动验证）
- 可选兼容：Create Aeronautics 1.3.x（内置依赖 Sable 2.0.x）——不安装也可正常运行本模组
- 可选联动：Create Railways Navigator 0.10.x（测试版本 0.10.2-beta + 前置 DragonLib 3.1.1）——仅自动播报功能需要；不安装时手动广播正常，自动页会显示提示
- 构建首次运行需要联网从中国镜像下载 Gradle 8.10.2（腾讯云镜像），之后可离线重复构建；编译依赖已全部内置于 `Source\libs`，无需下载 Maven 依赖

## 构建

在 `Source` 目录执行：

```bat
cd /d C:\Users\Administrator\Desktop\StationBroadcastMod\Source
gradlew.bat build
```

Git Bash 下可使用 `./gradlew build`。

构建成功后会自动把 jar 复制到 `..\Built\createplatformbroadcast-1.0.4.2.jar`（并清理 `Built` 中旧版本的 `stationbroadcast-*.jar` / `createplatformbroadcast-*.jar`），同时保留 `Source\build\libs\createplatformbroadcast-1.0.4.2.jar`。

## 安装到服务端与客户端

1. 服务端：把 `C:\Users\Administrator\Desktop\StationBroadcastMod\Built\createplatformbroadcast-1.0.4.2.jar` 复制到服务端游戏目录的 `mods\` 文件夹（如之前装有 `stationbroadcast-1.0.1.jar`、`createplatformbroadcast-1.0.2.jar`、`createplatformbroadcast-1.0.4.jar` 或 `createplatformbroadcast-1.0.4.1.jar`，请先移除旧 jar）。
2. 客户端：把**同一个** jar 复制到客户端启动器中该 NeoForge 1.21.1 实例的 `mods\` 文件夹（启动器通常为 `%APPDATA%\.minecraft\versions\<版本名>\mods`，第三方启动器为其对应版本目录下的 `mods`）。
3. 服务端与客户端都需要安装 NeoForge 21.1.x 与 Java 21。若安装 Create Railways Navigator 自动播报，服务端和客户端都应安装 CRN 及其前置；本模组 1.0.4 系列的网络协议版本为 2，联机时服务端与客户端都必须使用 1.0.4 系列（1.0.4、1.0.4.1 与 1.0.4.2 协议互通，但 1.0.4 客户端有创造物品栏崩溃问题、1.0.4.1 自动页有控件点击问题，建议统一使用 1.0.4.2；旧版 1.0.2 及更早版本无法互通）。
4. 启动服务端与客户端进入同一世界/服务器。单人游戏同样内置服务端逻辑，可直接测试。

## 使用方法

### 手动广播

1. 获取方块：创造模式可在独立标签页 **“平台广播”** 中找到“车站广播喇叭”；也可用 `/give @s stationbroadcast:station_speaker`，或按配方合成：铁锭/红石/音符盒按“铁 红 铁 / 铁 音符盒 铁 / 铁 红 铁”摆放。
2. 放置后右键打开“车站广播终端”，默认进入 **手动** 页：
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

### 自动播报（v1.0.4 起新增，需 Create Railways Navigator）

广播终端顶部有四个分页：**手动 / 自动 / 模板 / 过滤**。切换分页后点击底部“保存”即可写入配置；自动播报与手动文本互不影响（手动文本仍需非空，默认已带一条示例文本）。

- **自动页**：
  - **自动播报开关**：关闭时不做任何自动查询与播报。
  - **绑定车站**：点击按钮在 CRN 已知车站列表中循环选择（来自服务端同步的车站名）；重置为“未绑定”即停止自动播报。未安装/未激活 CRN 或没有已知车站时，页面下方会显示对应提示。
  - **提前开始秒数**（5–600，步进 5，默认 60）：在列车预计发车时间前多少秒开始播报“开始检票”。
  - **提前停止秒数**（0–600，步进 5，默认 10）：在发车时间前多少秒切换为“停止检票”；会自动限制不超过提前开始秒数。
  - **重复间隔**（0–300 秒，步进 5，默认 0 关闭）：在开始检票窗口内按间隔重复播报开始检票；0 表示只播一次。
  - **自动半径 / 自动音量 / 自动语速**：仅作用于自动播报（与手动广播设置独立）；半径 16/32/64/128，音量 0–100，语速 0.5x–2.0x。
- **模板页**：四类模板各一行（默认值见下），支持占位符：
  - 开始检票默认：`{车次}车次开始检票`
  - 停止检票默认：`{车次}车次停止检票`
  - 取消播报默认：`{车次}已取消`
  - 到达播报默认：`{车次}已到达`
  - 可用占位符：`{车次}`/`{train}`、`{线路}`/`{line}`、`{目的地}`/`{destination}`、`{站台}`/`{platform}`、`{车站}`/`{station}`、`{时间}`/`{time}`（预计发车时间，游戏内 24 小时制）、`{晚点}`/`{delay}`（如“晚点3分钟”或“正点”）。
  - `{车次}` 优先使用 CRN 线路名，其次列车名，最后回退为“列车”。
  - 开始/停止检票播报若开启“晚点播报”且列车晚点 ≥1 分钟，而模板中未写 `{晚点}`/`{delay}`，会自动在末尾追加“，晚点 X 分钟”。
- **过滤页**：
  - **线路过滤 / 车次过滤 / 站台过滤**：留空表示不过滤；多个关键词用 `,`、`，`、`、`、`;`、`；` 或换行分隔，任一关键词命中即可（不区分大小写的包含匹配）。
  - **晚点播报**（默认开）：自动在晚点时追加晚点提示。
  - **取消播报**（默认开）：车次被取消时播报一次取消模板。
  - **到达播报**（默认关）：非始发车次到达绑定车站时播报一次到达模板。
- **判定规则**：
  - 时间使用 CRN 世界时间（与游戏内时钟一致：24000 tick/天、1000 tick/小时、tick 0 对应 06:00）。
  - 以列车在绑定车站的预计发车时间 `dep` 为基准：开始检票窗口为 `[dep - 提前开始秒数, dep - 提前停止秒数)`；停止检票窗口为 `[dep - 提前停止秒数, dep + 10 秒]`。
  - 同一车次同一次停靠只播一次开始、一次停止、一次取消、一次到达；重复间隔仅用于“开始检票”。`dep + 10 秒` 之后不再补报。
  - 取消车次只播取消模板（若开启），不再播开始/停止检票。
  - 到达播报仅在开启、非始发、列车到达时间已到且未超过 `dep + 10 秒` 时触发一次。
  - 服务端每 20 tick（1 秒）查询一次绑定车站的后续车次（CRN BoardQuery：从当前时间起，范围至少 20 秒且覆盖提前秒数 + 60 秒，最多 64 条，包含已取消车次）；实际发车时间优先采用实时时间，计划时间用于计算晚点分钟数（相差不足 30 秒按正点，之后四舍五入到分钟）。
  - 自动播报独立于手动冷却，立即向自动半径内在线玩家发送，不要求玩家点击或红石触发；方块所在区块需加载才会检查与播报。

## 与 Create Aeronautics / Sable 的兼容

- 本模组对 Sable 是**可选依赖**（`neoforge.mods.toml` 中声明为 optional，排序 AFTER），未安装 Sable / Create Aeronautics 时行为不受影响。
- 在 Sable 子世界（例如 Create Aeronautics 飞艇、飞机等移动载具）上，方块的 `BlockPos` 位于子世界的绘图坐标（plot 坐标，数值很大）；本模组通过 `Sable.HELPER.projectOutOfSubLevel(level, Vec3)` 将喇叭方块中心投影为真实世界坐标，用于：
  - 广播半径内玩家判定（手动与自动播报）
  - 64 格使用/保存距离判定（`getAccessibleSpeaker`、`StationSpeakerMenu.stillValid`）
  - 保存配置后向附近玩家同步（`BroadcastManager.handleSave`）
- 方块实体访问、右键交互、GUI 打开、配置保存、红石信号检测与方块实体 Tick 均使用子世界方块自身坐标，已通过服务端加载/装配子世界验证可在绘图坐标下正常工作。
- 已验证版本：Create 6.0.10 + Create Aeronautics bundled 1.3.3 + Sable 2.0.7（NeoForge 21.1.268）。

## 与 Create Railways Navigator 的兼容

- 本模组对 CRN 是**可选依赖**（`neoforge.mods.toml` 中声明 optional，modId `createrailwaysnavigator`，排序 AFTER），未安装 CRN 时不会加载任何 CRN 类，手动功能完全正常。
- 所有 CRN 调用集中在 `com.stationbroadcast.compat.RailwayNavigatorCompat.Impl` 内部类中，并通过运行时 `ModList.get().isLoaded("createrailwaysnavigator")` 判断，异常会被捕获并只记录一次警告，不会导致游戏崩溃。
- 使用 CRN 0.10.2-beta 的公开 API：`RailwayBackendApi.isActive/getCurrentTime/getKnownStations/getBoard`、`BoardQuery`、`BoardEntry`、`StopTimes`、`StopVisitState`、`StationRef`、`LineRef`；对应签名已通过 `javap` 对照真实 CRN jar 字节码并编写编译期桩类验证。
- 已验证组合：NeoForge 21.1.268 + Create 6.0.10 + Create Aeronautics bundled 1.3.3 + Sable 2.0.7 + Create Railways Navigator 0.10.2-beta + DragonLib 3.1.1 专用服务端启动成功，无本模组或 CRN 相关报错；安装 CRN 与不安装 CRN 均可正常启动。

## 版本更新

- **v1.0.4.2**：修复“自动”页顶部控件点击无响应（手动页隐藏的 `MultiLineEditBox` 仍拦截鼠标事件）；其余功能与 1.0.4.1 相同，建议所有 1.0.4 系列用户升级。
- **v1.0.4.1**：修复 v1.0.4 客户端打开创造模式物品栏时的 `IncompatibleClassChangeError` 崩溃（`CreativeModeTab.Output` 存根改为接口，字节码使用 `invokeinterface`）；其余功能与 1.0.4 相同。
- **v1.0.4**：新增独立创造模式标签页“平台广播”；新增广播终端“自动 / 模板 / 过滤”分页与 Create Railways Navigator 自动播报（开始检票、停止检票、取消、到达），支持自定义模板与占位符、线路/车次/站台过滤、晚点播报、提前开始/停止秒数、重复间隔、自动半径/音量/语速，自动播报状态持久化到方块实体 NBT；网络协议升级为版本 2。（存在上述创造物品栏崩溃问题，已被 v1.0.4.1 取代；1.0.4.1 的自动页点击问题由 v1.0.4.2 修复）
- **v1.0.2**：发布名称改为 **Create: Platform Broadcast**；新增 Create 风格蓝图方块图标（`src/main/resources/icon.png`，`mods.toml` 中 `logoFile` 引用）；将车站广播喇叭加入创造模式物品栏；英文界面文字同步为 Platform Broadcast；内部 mod id 仍为 `stationbroadcast`，旧存档兼容。
- **v1.0.1**：新增 Create Aeronautics / Sable 移动子世界兼容；可选依赖声明；使用 `Sable.HELPER.projectOutOfSubLevel` 进行世界坐标投影。
- **v1.0.0**：首个版本，车站广播喇叭方块、广播终端 GUI、本地 Windows 中文 TTS、提示音、网络同步与红石触发。
- 说明：原计划的 v1.0.3 未单独发布，其“独立创造模式标签页”需求并入 v1.0.4。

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

- 配置保存在方块实体 NBT：手动配置键为 `Text`、`Radius`、`Volume`、`Speed`、`PlayStart`、`PlayEnd`、`RedstoneEnabled`、`AllowNonOp`；自动配置保存在 `Auto` 复合标签中；各车次的播报状态保存在 `AutoState` 列表中（最多保留 512 条，超过 600 秒未见自动清理）。重新加载世界/区块后保留；破坏方块会正常掉落自身。
- 网络负载（NeoForge Payload）：`broadcast`、`sync_config`（S2C，包含配置、车站列表与 CRN 可用状态）、`save_config`、`trigger`（C2S），注册于 `ModNetwork`，协议版本常量 `PROTOCOL_VERSION = "2"`。
- 广播文本最长 512 字符，服务端与客户端均做清洗；停顿单次上限 30 秒、总停顿上限 120 秒。自动模板最长 256 字符，过滤文本最长 128 字符，绑定车站最长 256 字符；同步的车站列表最多 256 个。

## 测试记录（本机完成）

- `gradlew.bat build --offline` 构建成功；`Built` 中仅保留 `createplatformbroadcast-1.0.4.2.jar`（253,689 字节，SHA-256 `f7dfbdfedd7a734df92ca0026c0f987efe87b0474b446685b15cf8dbe1a2c6f0`），jar 内含 `icon.png`、`ModCreativeTabs`、自动播报与 CRN 兼容类，`mods.toml` 版本为 `1.0.4.2`，未打包任何编译桩类（`mrjulsen`、`CreativeModeTab` 等均不存在于 jar）。
- 1.0.4.2 自动页点击修复验证：反编译 `libs/client-1.21.1-20240808.144430-srg.jar` 中 `MultiLineEditBox.mouseClicked`，确认其先执行 `withinContentAreaPoint` 再调用父类，不检查 `visible/active`；手动页文本框矩形（x=left+20..left+400, y=top+50..top+104）覆盖自动页第一、二行控件（自动开关/绑定车站/两个提前秒数滑块），因此隐藏后仍吞点击。新增 `StationSpeakerScreen$PageMultiLineEditBox`，字节码已确认 `mouseClicked` 与 `mouseDragged` 在 `!visible || !active` 时直接返回 `false`；其他输入控件（`EditBox`、`ValueSlider`）未重写 `mouseClicked`，走 `AbstractWidget` 的 `active && visible` 检查，不受影响。
- 1.0.4.1 创造物品栏崩溃修复验证：对照 `libs/neoforge-21.1.268-client.jar` 中 `CreativeModeTab$Output` 的接口定义，确认 `ModCreativeTabs` 编译后对 `Output.accept(ItemLike)` 使用 `invokeinterface`（1.0.4 因存根为类而错误使用 `invokevirtual`，在客户端构建创造标签页内容时触发 `IncompatibleClassChangeError`）；1.0.4.1 已修正并保留至 1.0.4.2。
- 自动化单元测试共 272 项断言全部通过：
  - 自动播报测试（`AutoTest`）181 项：占位符渲染与回退、时间格式（06:00/07:00/12:00/00:00）、晚点计算与追加规则、过滤分隔符/大小写/仅分隔符、模板与过滤清洗/截断、开始/停止/重复/取消/到达窗口边界、状态持久化 NBT、状态清理与 512 条上限、默认配置与范围钳制等。
  - 核心测试（`TestMain`）91 项：广播脚本停顿解析、配置默认值/半径/音量/语速钳制/文本清洗/NBT 读写、提示音波形时长与格式、TTS 语速映射等。
- 1.0.4.2 专用服务端启动测试（NeoForge 21.1.268 + Create 6.0.10 + Create Aeronautics bundled 1.3.3 + Sable 2.0.7 + Create Railways Navigator 0.10.2-beta + DragonLib 3.1.1）：模组列表显示 `Create: Platform Broadcast 1.0.4.2 (stationbroadcast)`，CRN 后端正常启动；通过服务端命令放置 `stationbroadcast:station_speaker` 并把 `Auto` 设为启用、绑定车站为 `Central`，`data get block` 确认 18 项自动配置全部写入并默认模板正确加载；服务器正常运行并自动 Tick 检查 CRN 无异常，正常停止退出码 0。未安装 CRN 的旧组合（1.0.2 测试记录）也验证过不安装 CRN 时可正常启动。
- 无 Sable / 无 CRN 兼容：CRN 调用隔离在嵌套类中，未安装时不加载；`ModList.get().isLoaded` 保护下不会出现类缺失。
- 说明：受限于自动化环境，1.0.4.2 未在真实图形客户端内手动点击验证本次自动页修复（修复依据为用户反馈的截图、原版 `MultiLineEditBox` 字节码分析与自行编写子类的字节码核对）；也未在含真实 CRN 车次数据的世界中触发实际自动播报。创造物品栏崩溃已由崩溃报告+存根修正核对；客户端逻辑、TTS 与音频播放通过独立调用与单元测试验证，自动引擎通过 181 项单元测试验证，服务端集成与 CRN 加载通过专用服务端实测验证。建议进入游戏后打开广播终端“自动”页点击“绑定车站”确认可循环切换。

## 常见问题

- 客户端没有声音：确认客户端运行在 Windows；检查 `logs/latest.log` 是否有 `VOICE=`；确认客户端游戏音量未静音；服务器不会代替客户端发声。
- 玩家收不到广播：只有半径内的在线玩家会收到；确认玩家在半径内且未屏蔽模组网络通道。手动与自动播报使用各自独立的半径/音量/语速设置。若喇叭安装在 Create Aeronautics 载具上，广播半径以载具在真实世界中的位置计算，请确认玩家位于载具实际位置附近。
- 飞艇/载具上的喇叭无法打开或提示太远：确认服务端与客户端均安装了兼容版本的 Sable（Create Aeronautics 已内置）；若载具已被拆解或子世界未加载，方块实体不可用。另请确认玩家距离载具真实位置不超过 64 格。
- 自动播报不触发：确认服务端与客户端都安装 CRN 及 DragonLib，且服务端 CRN 后端已启动（日志有 `[CRN Railway Backend] Train data backend started.`）；在“自动”页开启自动播报并绑定一个 CRN 已知车站，点击保存；确认方块所在区块已加载；确认列车在查询范围内且过滤条件未将其排除；取消车次只播取消、不播检票；`dep + 10 秒` 后不会再补报。若刚切换绑定车站，旧车次播报状态会被清空。
- 自动页显示“未安装铁路导航”或车站列表为空：未安装/未加载 CRN，或 CRN 后端尚未激活/尚未有已知车站；确认 mods 中同时有 Create Railways Navigator 与其前置 DragonLib。安装后需要重新打开广播终端以刷新车站列表。
- 联机时无法同步/进服后被踢：1.0.4 系列网络协议版本为 2，请确保服务端与所有客户端都使用 1.0.4 系列（推荐统一 `createplatformbroadcast-1.0.4.2.jar`），不要与 1.0.2 或更旧版本混用。
- 自动页按钮/滑块点不动：v1.0.4.1 及更早版本存在隐藏文本框拦截自动页顶部鼠标点击的问题，v1.0.4.2 已修复；请确认 mods 中使用 `createplatformbroadcast-1.0.4.2.jar` 并移除旧版 1.0.4/1.0.4.1 jar。
- 打开创造模式物品栏时游戏崩溃并提示本模组：这是 v1.0.4 的已知问题，v1.0.4.1 起已修复；请确认 mods 中使用 `createplatformbroadcast-1.0.4.2.jar` 并移除旧 jar。
- 非 OP 无法保存/触发：请让 OP 在 GUI 中打开“允许非 OP 操作”。
- 自定义 WAV 不生效：检查路径为运行目录下 `config\stationbroadcast\start.wav` / `end.wav`，且为可解码的 PCM WAV；损坏文件会自动回退。

## 许可

MIT，见 `LICENSE`。
