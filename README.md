# Create: Platform Broadcast（车站广播）v1.0.6-beta-2

Minecraft 1.21.1 / NeoForge 21.1.x 模组，发布名称：**Create: Platform Broadcast**，内部模组 ID：`stationbroadcast`（保持不变以兼容旧存档中的方块）。当前为 v1.0.6 的**测试版（beta-2）**。

放置“车站广播喇叭”方块后，右键打开广播终端：可编辑多行中文广播文本、停顿标签、广播半径、音量、语速、提示音开关与红石触发开关。保存后配置写入方块实体 NBT；手动点击“试听/播报”或红石信号上升沿触发时，服务端计算半径内在线玩家并通过自定义网络包下发广播内容，各客户端播放提示音并调用 **Windows 本地中文语音（SAPI / System.Speech，优先 Microsoft Huihui Desktop）** 朗读。不联网、不下载任何语音模型，不使用 Hugging Face / Piper。

v1.0.5 新增“广播服务器”方块：可将多个喇叭绑定到命名分组，通过服务器界面远程向指定分组播报、触发各喇叭已保存的手动播报，并配置最多 8 个每日定时播报时段。

v1.0.6 新增“站台显示器”方块（`stationbroadcast:platform_display`）：相邻并排的同朝向显示器会自动拼接为任意矩形大屏（最大 16×8），采用 LED 发车屏风格（黑底、红色表头、亮绿车次行、底部红色公告、橙色时钟），读取 Create Railways Navigator 后续车次显示车次、终到站、站台、状态（正在候车/正在检票/停止检票/晚点 X 分/已取消/已发车）与时间，底部显示手动公告（过长自动滚动）；只要绑定车站有车次处于“正在检票”状态，显示器即输出红石信号（15 级），停止检票或无检票车次时自动关闭；既可独立配置车站/过滤/标题/公告，也可同步广播服务器的绑定设置。显示器渲染完全使用原版文字/顶点绘制，不依赖也不打包 CRN 或 DragonLib。

## Fabric 分支说明（1.20.1）

本分支（`fabric`）是 v1.0.6-beta-2 的 **Fabric 1.20.1 移植版**，与 `main` 上的 NeoForge 1.21.1 版本相互独立；NeoForge 版本（`StationBroadcastMod\Built\createplatformbroadcast-1.0.6-beta-2.jar`）保持不变。

- 构建环境：Gradle 8.10.2（腾讯云镜像）+ Fabric Loom 1.8.13，`mappings loom.officialMojangMappings()`，Minecraft 1.20.1，Fabric Loader 0.16.14，Fabric API 0.92.13+1.20.1，Java 17（可用 JDK 21 运行 Gradle）。
- 入口点：主入口 `com.stationbroadcast.StationBroadcastMod`（`ModInitializer`），客户端入口 `com.stationbroadcast.client.ClientSetup`（`ClientModInitializer`）；模组元数据为 `src/main/resources/fabric.mod.json`（`minecraft: 1.20.1`，严格只匹配 1.20.1，因为 Fabric 的 `~1.20.1` 会匹配整个 1.20.x；`java: >=17`），访问放宽为 `stationbroadcast.accesswidener`（仅放宽 `MenuScreens.register`、`MenuScreens$ScreenConstructor`、`BlockEntityRenderers.register`、`BlockEntityType$BlockEntitySupplier`）。
- 网络：使用 1.20.1 Fabric Networking API v1 的通道方式（`ResourceLocation` 通道 + `FriendlyByteBuf`，通道名 `stationbroadcast:broadcast`、`sync_config`、`sync_server_config`、`sync_display_config`、`save_config`、`trigger`、`save_server_config`、`server_action`、`save_display_config`），服务端与客户端均在各自主线程处理收到的数据包。
- 构建方法（在 `mc-StationBroadcast-fabric` 目录）：

```bat
gradlew.bat build
```

首次构建需联网（Gradle 发行版、Mojang 1.20.1、Fabric Loader/API、映射及 LWJGL 3.3.2 运行时库），之后可 `gradlew.bat build --offline`；产物为 `build\libs\createplatformbroadcast-1.0.6-beta-2-fabric.jar`（不包含 `de/mrjulsen/**`、`dev/ryanhcode/**` 编译桩，也不打包 CRN / DragonLib / Create / Sable）。安装时放入 Fabric 1.20.1 实例（或服务端）的 `mods\`，并同时安装 Fabric API。

**功能范围与兼容**：Fabric 1.20.1 生态已有 Create Fabric（6.0.8.1+）与 Create Railways Navigator Fabric（0.10.2-beta+mc1.20.1-C6-Fabric，需 DragonLib 1.20.1-beta-3.0.28+ 与 Create Fabric 6.0.7+），本模组为可选集成、不强制依赖：

- 可用与内置：车站广播喇叭（手动多行文本、停顿标签、半径/音量/语速、提示音、红石触发、Windows 本地 SAPI 中文语音）、独立创造标签页与方块配方/战利品表；广播服务器（绑定/分组/扫描绑定/远程播报/每日 8 时段定时播报）；站台显示器（拼接大屏、LED 风格、标题/副标题/公告滚动、时钟日期、独立/同步广播服务器配置、界面与配置同步网络包、检票红石信号逻辑）。
- Create Railways Navigator（可选）：`RailwayNavigatorCompat` 通过 `FabricLoader.isModLoaded("createrailwaysnavigator")` 启用，使用的 `de.mrjulsen.crn.api.core.*` 与 `de.mrjulsen.crn.core.timing.StopTimes` 接口已对照 CRN Fabric 0.10.2-beta+mc1.20.1-C6-Fabric 的 jar 核对一致；未安装 CRN 时车次表与自动播报自动降级为不可用（站台显示器仍可作公告屏使用；依赖“正在检票”车次的红石信号不会激活）。CRN 集成尚未在 1.20.1 游戏内实测。
- Sable 移动子世界兼容：Sable 目前仅面向 1.21.1 Create Aeronautics，1.20.1 上无对应 Fabric 版本；`SableCompat` 通过 `FabricLoader.isModLoaded("sable")` 判断，不存在时不激活，不影响运行。
- 网络协议版本仍为 `4`，与 NeoForge 版不互通（联机时服务端与客户端都使用 Fabric 版即可）。
- 测试版启动提示：Fabric 版同样包含 `BetaNoticeScreen`（`ClientSetup` 通过 `ScreenEvents.AFTER_INIT` 在标题界面首次出现时弹出）；只要 `fabric.mod.json` 中的版本号包含 `beta`（当前为 `1.0.6-beta-2-fabric`），每次启动游戏都会弹出测试版提示，按 ESC 或“已知晓，继续进入”关闭；正式版版本号不含 beta 时不会弹出。

## 版本亮点

- **v1.0.6-beta-2（测试版）**：新增 **站台显示器** 方块（`stationbroadcast:platform_display`）。同朝向相邻放置自动拼接为可拼接屏幕（最大宽 16、高 8、总方块数 128，非矩形布局按外接矩形定位，过大时显示“屏幕过大”）；屏幕为 LED 发车屏风格：近黑底色、红色列表头（车次 / 终到站 / 站台 / 状态 / 时间）、亮绿车次行、红色底部公告、橙色时钟与日期、状态指示点，顶部另有标题与副标题；中部为 CRN 后续车次表（显示行数 1–8 可调，按发车时间排序，实时状态：正在候车、正在检票、停止检票、晚点 X 分、已取消、已发车），底部为手动滚动公告；修复了显示器覆盖层因 JOML 矩阵行列顺序写反而导致屏幕不可见的问题（现已在安装 ImmediatelyFast / Sodium / EntityCulling 的客户端实例中验证正常显示）；右键打开单页配置界面，可切换“独立配置 / 同步广播服务器”、选择附近已加载的广播服务器、绑定车站与线路/车次/站台过滤、开关车次显示、编辑标题/副标题/公告、设置行数与非 OP 权限，并实时显示当前同步来源与过滤摘要；不打包 CRN / DragonLib（仍为可选依赖），未安装 CRN 或未绑定车站时仍可作为公告屏使用；网络协议升级为版本 4。v1.0.6-beta-2 在其基础上新增**检票红石信号**：绑定车站有车次处于“正在检票”时，整块屏幕的每个方块都会输出 15 级红石信号（`powered=true`），停止检票、车次取消/发车或没有检票车次时自动关闭（`powered=false`）。此版本为测试版，功能与 1.0.6 正式版预期相同，欢迎反馈界面与显示效果问题。
- **v1.0.5**：新增 **广播服务器** 方块（`stationbroadcast:broadcast_server`），支持绑定多个喇叭并按下命名分组管理（最多 128 个绑定），支持绑定模式右键绑定/潜行右键解绑、扫描绑定 24 格内已加载喇叭、指定/移除/清空绑定；提供 **远程播报**（对目标分组内所有已加载喇叭播放统一文本，各喇叭沿用自身音量/语速/提示音/半径）与 **定时播报**（8 个每日时段，5 分钟步进，按游戏内时间到点自动播报，空白或未启用时段跳过，触发记录持久化）；网络协议升级为版本 3。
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
   └─ createplatformbroadcast-1.0.6-beta-2.jar   编译产物（可直接放入 mods）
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

构建成功后会自动把 jar 复制到 `..\Built\createplatformbroadcast-1.0.6-beta-2.jar`（并清理 `Built` 中旧版本的 `stationbroadcast-*.jar` / `createplatformbroadcast-*.jar`），同时保留 `Source\build\libs\createplatformbroadcast-1.0.6-beta-2.jar`。

## 安装到服务端与客户端

1. 服务端：把 `C:\Users\Administrator\Desktop\StationBroadcastMod\Built\createplatformbroadcast-1.0.6-beta-2.jar` 复制到服务端游戏目录的 `mods\` 文件夹（如之前装有 `stationbroadcast-1.0.1.jar`、`createplatformbroadcast-1.0.2.jar`、`createplatformbroadcast-1.0.4.jar`、`createplatformbroadcast-1.0.4.1.jar`、`createplatformbroadcast-1.0.4.2.jar`、`createplatformbroadcast-1.0.5.jar` 或 `createplatformbroadcast-1.0.6.jar`，请先移除旧 jar）。
2. 客户端：把**同一个** jar 复制到客户端启动器中该 NeoForge 1.21.1 实例的 `mods\` 文件夹（启动器通常为 `%APPDATA%\.minecraft\versions\<版本名>\mods`，第三方启动器为其对应版本目录下的 `mods`）。
3. 服务端与客户端都需要安装 NeoForge 21.1.x 与 Java 21。若安装 Create Railways Navigator 自动播报或站台显示器车次信息，服务端和客户端都应安装 CRN 及其前置；本模组 1.0.6-beta-2 的网络协议版本为 4，联机时服务端与客户端必须使用同一版本（旧版 1.0.5 协议为 3，无法与 1.0.6 互通）。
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

### 广播服务器与定时播报（v1.0.5 起新增）

1. 获取方块：创造模式独立标签页 **“平台广播”** 中有“广播服务器”；也可用 `/give @s stationbroadcast:broadcast_server`，或按配方合成：铁锭/红石/钻石按“铁 红 铁 / 红 钻 红 / 铁 红 铁”摆放。
2. 放置后右键打开“广播服务器”界面，顶部有 **喇叭与分组 / 远程播报 / 定时播报** 三个分页；右键操作距离为 64 格，默认允许非 OP 操作（可在界面中关闭，关闭后需要 OP 权限等级 2）。
3. **喇叭与分组** 页：
   - 在“分组名称”中填写分组名（1-24 字，默认“默认”），可绑定最多 128 个喇叭；分组不用预先创建，绑定多个分组后自动形成分组列表，分组匹配不区分大小写。
   - **绑定模式**：点击“绑定模式”后关闭界面，右键点击喇叭即可把它绑定到当前分组；潜行+右键喇叭可解绑。绑定模式 10 分钟内有效，若广播服务器被破坏或找不到会提示并取消。
   - **扫描并绑定**：一键绑定广播服务器 24 格范围内已加载的喇叭到当前分组（跳过已绑定的喇叭）。“清空全部绑定”可移除所有绑定。
   - 已绑定列表支持“上一个 / 下一个”选择、“所选喇叭设为当前分组”、“解绑所选喇叭”。
   - **远程播报** 页：输入远程播报内容（最长 512 字符），用“目标分组”按钮在“全部”和各分组之间循环选择；点击“远程播报本条文本”后，目标分组内所有已加载的绑定喇叭各自沿用自身的音量、语速、提示音和半径播放该文本；点击“触发所绑定喇叭原配置”则让目标分组内每个喇叭播放其自身已保存的手动播报内容。修改后需先点击底部“保存”。
   - **定时播报** 页：共 8 个每日时段，可设置每日时间（00:00–23:55，5 分钟步进）、启用开关、目标分组（“全部”或指定分组）和播报内容（最长 256 字符），也可清空本时段；空白或未启用的时段自动跳过。时间按游戏内时间计算（`dayTime=0` 对应 06:00，每 1000 tick 为 1 小时），服务端每秒检查一次，到点窗口内触发一次并持久化触发记录，避免重载/重启后重复播报。修改后点击底部“保存”生效。
   - 广播服务器配置与定时触发记录保存在方块实体 NBT 的 `ServerConfig` 与 `ServerState` 中；破坏方块会正常掉落自身。

### 站台显示器（v1.0.6 起新增，1.0.6-beta-2 为 LED 发车屏风格）

1. 获取方块：创造模式独立标签页 **“平台广播”** 中有“站台显示器”；也可用 `/give @s stationbroadcast:platform_display`，或按配方合成：铁锭/红石/玻璃按“铁 红 铁 / 红 玻 红 / 铁 红 铁”摆放。
2. 放置与拼接：把同朝向的显示器相邻放置（左右或上下），它们会自动连接成一块大屏；任意矩形或不规则形状均按外接矩形定位（缺失方块处留空，不影响整屏排版），最大支持宽 16 × 高 8、共 128 块；超出限制时屏幕中央显示“屏幕过大”。屏幕朝向由放置时玩家面对的方向决定，可用扳手/命令调整。
3. 屏幕内容（面向屏幕正面观看时，LED 发车屏配色）：
   - 整体：近黑色底板；上方为标题栏，左侧中文标题（默认“列车到发信息”）与英文副标题（默认“PLATFORM DEPARTURE”，橙色系），右侧为橙色游戏内时钟/日期与状态指示点（绿色=车次可用、黄色=未检测到 CRN、青色/琥珀色=仅公告模式）。
   - 中部车次表：表头为**红色**文字，列依次为 **车次 / 终到站 / 站台 / 状态 / 时间**；车次行主体为**亮绿色**文字，显示绑定车站的 CRN 后续车次，车次取 CRN 列车名（缺省时用线路名），状态根据当前时间实时计算：正在候车（绿）、正在检票（绿）、停止检票（红）、晚点 X 分（黄）、已取消（红）、已发车（灰）；已发车车次保留 200 游戏刻（10 秒）后移除；按发车时间排序，显示行数可在界面中设置 1–8 行。
   - 底部滚动公告：**红色**文字，手动公告文字放得下时居中静态显示，过长时从右向左循环滚动；未安装 CRN 或未绑定车站时仍会显示公告，车次区域显示对应提示。
   - 显示器渲染只使用原版 `Font` / `RenderType.text` 与顶点矩形绘制，**不打包** CRN 或 DragonLib，不需要安装额外前置即可显示公告屏；CRN 仅用于读取车次数据（可选）。
4. 右键打开“站台显示器”单页配置界面（操作距离 64 格，默认允许非 OP 操作），包含：
   - **数据来源**：在“独立配置”与“同步广播服务器”间切换；选择同步时需再选择广播服务器（自动列出附近 32 格内已加载的广播服务器，可在按钮上循环选择，也可保留当前配置的坐标）。
   - **绑定车站 / 显示 CRN 车次开关 / 线路过滤 / 车次过滤 / 站台过滤 / 显示行数**：仅在独立配置时生效；同步模式下这些值改用广播服务器首个已绑定且设置了自动车站的喇叭的自动配置（车站、线路/车次/站台过滤、公告留空时改用服务器的远程播报文字）。若绑定的广播服务器未加载或超出范围，会回退到独立配置并在界面显示提示。
   - **标题 / 副标题 / 底部滚动公告**：所有模式均可编辑；标题留空会恢复默认“列车到发信息”，公告最长 200 字符。
   - 界面顶部显示当前同步来源摘要，底部显示“保存 / 关闭”；保存后会立即同步到整块屏幕及附近正在查看该屏幕的玩家。配置与渲染数据保存在方块实体 NBT 的 `DisplayConfig` / `DisplayData` 中，并随拼接关系同步写入组内所有方块；破坏任意一块会重新计算屏幕布局与新的主方块。
5. CRN 车次数据每 40 游戏刻（2 秒）在主方块刷新一次并分发到组内所有方块；屏幕过大、CRN 不可用或车站未绑定时不会报错，只显示对应本地化提示。
6. 红石信号输出（v1.0.6-beta-2 起）：当绑定车站的显示车次中任意一行处于“正在检票”（CRN 标记为当前停靠、或距发车 60 秒至 10 秒之间且未晚点/取消）时，整块屏幕的**每一个方块**都会作为红石信号源输出 15 级信号（方块状态 `powered=true`），可在屏幕任意一块旁边直接接红石粉、红石灯、活塞、铁门等；所有车次都离开检票状态（进入“停止检票 / 已发车 / 已取消”，或没有车次）后信号自动关闭（`powered=false`）。同步广播服务器模式下按解析后的车站与过滤判断；关闭“显示 CRN 车次”、未绑定车站或未安装 CRN 时信号始终为关闭。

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

- **v1.0.6-beta-2（测试版）**：在 v1.0.6-beta-1 内容基础上，为站台显示器新增**检票红石信号输出**：绑定车站的显示车次中出现“正在检票”行时，整块屏幕的每个方块输出 15 级红石信号（方块状态 `powered=true`），所有车次停止检票、发车、取消或没有检票车次后自动关闭（`powered=false`）；`blockstates/platform_display.json` 补齐 `powered=true/false` 变体；信号判定逻辑 `PlatformDisplayLogic.hasBoarding` 加入单元测试。同时修复站台显示器“屏幕一大就暴露后面”的渲染问题：屏幕底面、表头、列头、行面板与滚动条底色由半透明改为不透明，避免方块自身的木框/灯条贴图透出；所有填充改用带多边形偏移的渲染层（`RenderType.textPolygonOffset`）并把屏幕平面从方块正面外移 0.02 格、拉开背景/面板/分隔线/文字层次间距，消除大屏时的深度冲突。单元测试 688 项断言全部通过；服务端烟雾测试结果与修复前一致；在含 Sodium / ImmediatelyFast / EntityCulling 的测试客户端中用 8×4（32 块）大屏实测，整屏为干净的不透明 LED 面板，不再透出方块模型。另修复大屏时屏幕透出后方方块模型纹理的问题：底色与面板改为不透明（原半透明底色会透出木框/灯条贴图），覆盖层改用带多边形偏移的文字渲染层并加大屏幕离面距离与层次间距，8×4 大屏不再暴露方块贴图。
- **v1.0.6-beta-1（测试版，LED 风格）**：新增“站台显示器”方块（`stationbroadcast:platform_display`，配方为铁锭/红石/玻璃：`铁 红 铁 / 红 玻 红 / 铁 红 铁`）。同朝向相邻显示器自动拼接为大屏（最大 16×8、128 块，超出显示“屏幕过大”），采用 LED 发车屏风格（近黑底、红表头“车次/终到站/站台/状态/时间”、亮绿车次行、红公告、橙时钟）；显示 CRN 后续车次表（1–8 行可调，实时状态含候车/检票/停检/晚点/取消/发车）与底部滚动公告，顶部含标题/副标题/时钟/日期/状态点；支持“独立配置”与“同步广播服务器绑定”两种数据来源，单页 GUI 可配置车站、过滤、行数、标题、副标题、公告、权限并显示同步摘要；修复显示器覆盖层因 JOML 矩阵行列顺序写反而不可见的问题；新增网络负载 `sync_display_config`（S2C）与 `save_display_config`（C2S），协议版本升级为 4；未安装 CRN 时仍可作为公告屏使用；不打包 CRN / DragonLib。
- **v1.0.5**：新增“广播服务器”方块（`stationbroadcast:broadcast_server`，配方为铁锭/红石/钻石：`铁 红 铁 / 红 钻 红 / 铁 红 铁`），支持最多 128 个喇叭绑定与命名分组（默认分组“默认”，大小写不敏感）、绑定模式（关闭界面后右键喇叭绑定/潜行右键解绑，10 分钟有效）、扫描并绑定 24 格内已加载喇叭、选择/改组/解绑/清空；新增“远程播报”页（按目标分组或全部，通过所有已加载的绑定喇叭播放统一文本，或触发各喇叭原配置，各喇叭使用自身音量/语速/提示音/半径）与“定时播报”页（8 个每日时段，5 分钟步进，按游戏内时间到点播报，触发记录持久化）；网络协议升级为版本 3。修复新版本静态初始化顺序导致的 `SpeakerConfig.DEFAULT.auto` 为空问题（放置/同步默认喇叭时写入 NBT 触发 `NullPointerException`）。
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

- 配置保存在方块实体 NBT：手动配置键为 `Text`、`Radius`、`Volume`、`Speed`、`PlayStart`、`PlayEnd`、`RedstoneEnabled`、`AllowNonOp`；自动配置保存在 `Auto` 复合标签中；各车次的播报状态保存在 `AutoState` 列表中（最多保留 512 条，超过 600 秒未见自动清理）。广播服务器配置保存在 `ServerConfig` 中（`Speakers` 绑定列表、`BindGroup`、`RemoteText`、`RemoteGroup`、`Schedules` 8 个每日时段、`AllowNonOp`），定时触发记录保存在 `ServerState` 的 `LastDays` 中。站台显示器配置保存在 `DisplayConfig`（`ShowTrains`、`LinkServer`、`ServerPos`、`BoundStation`、`LineFilter`、`TrainFilter`、`PlatformFilter`、`Title`、`Subtitle`、`Notice`、`MaxRows`、`AllowNonOp`），渲染数据保存在 `DisplayData`（`Rows`、`StationName`、`RailwayAvailable`、`Oversized`、`Notice`），拼接信息保存在 `GroupWidth`、`GroupHeight`、`Col`、`Row`、`IsLeader`、`HasConfig`。重新加载世界/区块后保留；破坏方块会正常掉落自身。
- 网络负载（NeoForge Payload）：`broadcast`、`sync_config`（S2C，包含普通喇叭配置、车站列表与 CRN 可用状态）、`save_config`、`trigger`（C2S）、`sync_server_config`（S2C，广播服务器配置与绑定模式状态）、`save_server_config`、`server_action`（C2S，绑定模式开关/扫描绑定/远程播报/触发原配置）、`sync_display_config`（S2C，站台显示器配置、车站列表、CRN 可用状态、附近广播服务器、同步来源与解析出的车站/过滤）、`save_display_config`（C2S），注册于 `ModNetwork`，协议版本常量 `PROTOCOL_VERSION = "4"`。
- 广播文本最长 512 字符（远程播报文本同为 512 字符），服务端与客户端均做清洗；停顿单次上限 30 秒、总停顿上限 120 秒。自动模板最长 256 字符，过滤文本最长 128 字符，绑定车站最长 256 字符；同步的车站列表最多 256 个。定时播报文本最长 256 字符，分组名称最长 24 字符，广播服务器最多绑定 128 个喇叭。站台显示器标题/副标题最长 48 字符、公告最长 200 字符、显示行数 1–8；附近广播服务器列表最多 16 个、每个屏幕拼接组最多 256 块（可视上限 16×8 / 128 块）。

## 测试记录（本机完成）

- `gradlew.bat build --offline` 构建成功；`Built` 中仅保留 `createplatformbroadcast-1.0.6-beta-2.jar`（402,936 字节，SHA-256 `c39d05241cebad1f21bf7c6b3a0384436f214103e1aa6acc4c358d42422624d4`），jar 内包含 `icon.png`、`ModCreativeTabs`、广播服务器、站台显示器方块/方块实体/界面/渲染器/网络包与自动播报、CRN 兼容类，`mods.toml` 版本为 `1.0.6-beta-2`，未打包任何编译桩类（`mrjulsen`、`CreativeModeTab` 等均不存在于 jar），也未打包 CRN / DragonLib。
- 自动化单元测试共 688 项断言全部通过：
  - 初始化顺序回归测试（`InitOrderTest`）20 项：在全新 JVM 中先触碰 `BroadcastSchedule` / `BroadcastServerConfig`，再验证 `AutoSettings` 数值校验、`SpeakerConfig.DEFAULT.auto()`、NBT 写入与读取、网络编解码往返均非空且保持默认值（用于防止 v1.0.5 测试版出现的静态初始化循环空指针再次发生）。
  - 自动播报测试（`AutoTest`）190 项：占位符渲染与回退、时间格式、晚点计算与追加规则、过滤分隔符/大小写/仅分隔符、模板与过滤清洗/截断、开始/停止/重复/取消/到达窗口边界、状态持久化 NBT、状态清理与 512 条上限、默认配置与范围钳制、循环列车跨周期状态键（同车次下一圈重新播报、同一圈晚点不重复、忽略旧格式状态键）等。
  - 核心测试（`TestMain`）91 项：广播脚本停顿解析、配置默认值/半径/音量/语速钳制/文本清洗/NBT 读写、提示音波形时长与格式、TTS 语速映射等。
  - 广播服务器测试（`ServerTest`）167 项：`BoundSpeaker` 默认值/清洗/NBT/非法条目、`BroadcastSchedule` 5 分钟吸附/文本上限/NBT、`BroadcastServerConfig` 默认值/去重/128 上限/分组查询（大小写不敏感）/NBT/旧数据兼容/`allowNonOp`、定时器时间换算/每日时间与 `dayTime` 换算/跨天触发序号/到期窗口/5 分钟吸附边界，以及配置/动作/同步负载的编解码与恶意/损坏数据校验。
  - 站台显示器测试（`DisplayTest`）220 项：`PlatformDisplayConfig` 默认值/字符串清洗/标题回退/长度与行数钳制/`with*`/NBT 往返与缺省兼容/编解码及非法行数拒绝；`DisplayRow` 空值占位/截断/延迟钳制/各状态编解码与非法状态/延迟拒绝；`PlatformDisplayData` 行数归一化（最多 8、跳过 null）/NBT/编解码及非法行数拒绝；`PlatformDisplayLogic` 状态窗口边界（候车/检票/停检/晚点/取消/发车/宽限）/过滤/排序/行数上限/占位与颜色/检票红石判定 `hasBoarding`（null、空行、仅候车、停检、晚点、取消、发车均关闭，任意一行为正在检票即开启）；`PlatformDisplayShape` 单块、3×2、四个朝向、缺失左上角的不规则 L 形、孔洞与 16×8 / 16 宽 / 8 高 / 超限判定。
- 1.0.6-beta-2 专用服务端启动测试（NeoForge 21.1.268 + Create 6.0.10 + Create Aeronautics bundled 1.3.3 + Sable 2.0.7 + Create Railways Navigator 0.10.2-beta + DragonLib 3.1.1，复用 1.0.6-beta-1 时创建的测试世界，`forceload` 区块保持加载）：模组列表显示 `Create: Platform Broadcast 1.0.6-beta-2 (stationbroadcast)`；2×2 拼接的 4 块 `platform_display[facing=north]` 升级后 `GroupWidth=2`、`GroupHeight=2`、`Col/Row=0/1`、`IsLeader`、`HasConfig`、`DisplayConfig` 与 `DisplayData` 保持正常；`execute if block ... stationbroadcast:platform_display[powered=false]` 确认新增的 `powered` 方块状态存在且无检票车次时默认关闭；同步广播服务器模式下 `LinkServer=1b`、`DisplayData.Notice` 回退为 `Server remote notice`；服务器正常停止，退出码 0，无本模组异常。渲染修复后（不透明底色 + 多边形偏移 + 外移平面）以同一 jar 重跑该服务端烟雾测试，命令输出与修复前逐条一致，服务器正常停止，退出码 0，无本模组异常。
- 1.0.6-beta-2 客户端 8×4 大屏显示验证（Sodium 0.8.15 + ImmediatelyFast 1.6.16 + EntityCulling 1.12.3 + Sable 2.0.7 + Create 6.0.10 + CRN 0.10.2-beta + DragonLib 3.1.2 的 NeoForge 1.21.1 客户端实例）：在已有 8×4（32 块）`platform_display` 大屏前以第一人称直视截图，整屏为纯黑不透明 LED 面板，标题“列车到发信息 PLATFORM DEPARTURE”、橙色时钟、红色表头分隔线、列头、绿色车次行、行分隔线、底部红色滚动公告均正常显示，木框/青色灯条等方块贴图不再透出。
- 1.0.6-beta-1 专用服务端启动测试（NeoForge 21.1.268 + Create 6.0.10 + Create Aeronautics bundled 1.3.3 + Sable 2.0.7 + Create Railways Navigator 0.10.2-beta + DragonLib 3.1.1，全新世界并用 `forceload` 保证测试区块进入方块刻）：模组列表显示 `Create: Platform Broadcast 1.0.6-beta-1 (stationbroadcast)`；放置 4 块 `platform_display[facing=north]`（2×2）后 `data get block` 确认 `GroupWidth=2`、`GroupHeight=2`、`Col=0/1`、`Row=0/1`、仅原点 `IsLeader=1b`、四块 `HasConfig=1b`，`DisplayData` 含 `RailwayAvailable`、空 `Rows` 与默认公告；对原点 `data merge` 配置（如 `Title="Platform 1"`）后整组 `DisplayConfig` 与 `DisplayData.Notice` 同步更新；再放置广播服务器并切换到 `LinkServer=1b`、公告留空，确认整屏 `DisplayConfig.LinkServer=1b` 且 `DisplayData.Notice` 回退为服务器远程文本 `Server remote notice`；服务器正常停止，退出码 0，无本模组异常。
- 1.0.6-beta-1 客户端显示验证（渲染代码与 1.0.6-beta-2 相同）：在安装了 Create 6.0.10、Create Railways Navigator 0.10.2-beta、DragonLib 3.1.2/3.1.1、Sable 2.0.7、ImmediatelyFast 1.6.16、Sodium、EntityCulling 的 NeoForge 1.21.1 客户端实例中实际启动游戏、放置并观察站台显示器：确认 LED 风格大屏（黑底、红色表头、亮绿车次行、红色底部公告、橙色时钟）正常渲染、覆盖层位于屏幕正面、随朝向与拼接尺寸正确铺满整屏，无崩溃与渲染报错；用户已在游戏内确认显示无误。
- 1.0.5 专用服务端启动测试记录（NeoForge 21.1.268 + Create 6.0.10 + Create Aeronautics bundled 1.3.3 + Sable 2.0.7 + Create Railways Navigator 0.10.2-beta + DragonLib 3.1.1）：模组列表显示 `Create: Platform Broadcast 1.0.5 (stationbroadcast)`，CRN 后端正常启动；放置默认 `stationbroadcast:station_speaker` 后 `data get block` 正常输出包含完整默认 `Auto` 的配置（验证空指针修复）；放置 `broadcast_server` 并写入绑定喇叭（分组 `站台A`）和每日 06:00 的 `Schedules` 后，`data get block` 确认 `ServerConfig`（`Speakers`、`BindGroup`、`RemoteText`、`RemoteGroup`、`Schedules`、`AllowNonOp`）完整保存，执行 `time set 24000` 后日志出现 `Scheduled broadcast #1 fired ... time=06:00 ... matched=1, activeSpeakers=1`，服务器正常停止退出码 0。未安装 CRN 的旧组合（1.0.2 测试记录）也验证过不安装 CRN 时可正常启动。
- 历史版本验证记录：v1.0.4.2 自动页点击修复通过反编译 `MultiLineEditBox.mouseClicked` 与子类 `PageMultiLineEditBox` 字节码核对；v1.0.4.1 创造物品栏崩溃修复通过对照 `CreativeModeTab.Output` 接口定义与 `ModCreativeTabs` 字节码（`invokeinterface`）核对；两项修复均保留至 1.0.5。
- 无 Sable / 无 CRN 兼容：CRN 调用隔离在嵌套类中，未安装时不加载；`ModList.get().isLoaded` 保护下不会出现类缺失。
- 说明：站台显示器已在真实图形客户端中人工验证渲染效果（见上方客户端显示验证记录）；配置界面各项点击、独立/同步模式切换与 CRN 实时车次读取的逐项交互仍建议进入游戏后按需确认：放置显示器并拼接屏幕、右键打开界面绑定车站、确认表中出现 CRN 后续车次与状态变化。服务端拼接、配置同步、数据刷新与远程公告回退已通过专用服务端命令验证。

## 常见问题

- 客户端没有声音：确认客户端运行在 Windows；检查 `logs/latest.log` 是否有 `VOICE=`；确认客户端游戏音量未静音；服务器不会代替客户端发声。
- 玩家收不到广播：只有半径内的在线玩家会收到；确认玩家在半径内且未屏蔽模组网络通道。手动与自动播报使用各自独立的半径/音量/语速设置。若喇叭安装在 Create Aeronautics 载具上，广播半径以载具在真实世界中的位置计算，请确认玩家位于载具实际位置附近。
- 飞艇/载具上的喇叭无法打开或提示太远：确认服务端与客户端均安装了兼容版本的 Sable（Create Aeronautics 已内置）；若载具已被拆解或子世界未加载，方块实体不可用。另请确认玩家距离载具真实位置不超过 64 格。
- 自动播报不触发：确认服务端与客户端都安装 CRN 及 DragonLib，且服务端 CRN 后端已启动（日志有 `[CRN Railway Backend] Train data backend started.`）；在“自动”页开启自动播报并绑定一个 CRN 已知车站，点击保存；确认方块所在区块已加载；确认列车在查询范围内且过滤条件未将其排除；取消车次只播取消、不播检票；`dep + 10 秒` 后不会再补报。若刚切换绑定车站，旧车次播报状态会被清空。循环列车按“车次+本圈计划发车时刻”记录播报状态，每一圈都会重新播报，同一圈因晚点改变实际发车时刻不会重复播报。
- 自动页显示“未安装铁路导航”或车站列表为空：未安装/未加载 CRN，或 CRN 后端尚未激活/尚未有已知车站；确认 mods 中同时有 Create Railways Navigator 与其前置 DragonLib。安装后需要重新打开广播终端以刷新车站列表。
- 联机时无法同步/进服后被踢：1.0.6 系列网络协议版本为 4，请确保服务端与所有客户端都使用同一版本（当前测试版推荐统一 `createplatformbroadcast-1.0.6-beta-2.jar`），不要与 1.0.5 或更旧版本混用。
- 站台显示器不显示车次：确认服务端与客户端都安装 CRN 及 DragonLib（状态点为黄色表示未检测到 CRN），并在显示器界面绑定一个 CRN 已知车站；若使用“同步广播服务器”，还需确认绑定的广播服务器已加载、范围内且其绑定的喇叭已设置自动车站；未绑定车站时屏幕会提示“尚未绑定车站”，此时底部公告仍可正常显示。
- 站台显示器屏幕不拼接或显示“屏幕过大”：只有同朝向且相邻（左右/上下）的显示器会自动拼接；最大支持宽 16 × 高 8、共 128 块，超出会显示“屏幕过大”；不规则形状按外接矩形定位，缺失方块的位置会留空。
- 站台显示器没有权限或打不开：操作距离为 64 格；默认“允许非 OP 操作”为开，若关闭则需要 OP 权限等级 2。
- 站台显示器公告不滚动：公告文字能完整放入底部区域时会居中静态显示，超过区域宽度才会循环滚动；公告留空时同步模式会改用广播服务器的远程播报文字。
- 站台显示器没有输出红石信号：信号仅在绑定车站的显示车次出现“正在检票”时开启（v1.0.6-beta-2 起），需已安装并激活 CRN、已绑定车站且开启“显示 CRN 车次”；车次进入“停止检票 / 已发车 / 已取消”或没有检票车次时信号自动关闭；延迟中的车次显示为“晚点 X 分”期间不输出信号。信号由整块屏幕的每个方块输出，可直接在任意一块旁边接红石线；主方块每 2 秒刷新一次，状态变化后最迟约 2 秒内生效。
- 广播服务器远程/定时播报没有声音：确认目标分组内有已绑定喇叭、喇叭所在区块已加载且未在冷却；远程播报与定时播报均沿用各喇叭自身的广播半径、音量、语速与提示音，范围内需有在线玩家。修改分组/文本/时段时间后请点击底部“保存”；若提示“已匹配到喇叭，但它们所在区块未加载或正在冷却”，请靠近或加载对应区块后重试。
- 绑定模式下右键喇叭没有绑定：确认已先打开广播服务器界面并在“喇叭与分组”页开启“绑定模式”，关闭界面后 10 分钟内在 64 格范围内右键喇叭；潜行+右键可解绑。也可直接使用“扫描并绑定 24 格内喇叭”。
- 定时播报不触发：确认对应时段的启用开关已开启且文本非空并已点击“保存”；时间按游戏内时间计算（`dayTime=0` 是 06:00，不是 00:00），可用 `/time set` 验证；广播服务器所在区块需加载。同一时段每天只触发一次，触发记录保存在方块实体中。
- 打开广播服务器界面报错或没有权限：默认允许非 OP 操作，若管理员关闭了该开关则需要 OP 权限等级 2；请确认距离广播服务器不超过 64 格。
- 自动页按钮/滑块点不动：v1.0.4.1 及更早版本存在隐藏文本框拦截自动页顶部鼠标点击的问题，v1.0.4.2 起已修复并保留至 1.0.6-beta-2；请确认 mods 中使用 `createplatformbroadcast-1.0.6-beta-2.jar` 并移除旧 jar。
- 打开创造模式物品栏时游戏崩溃并提示本模组：这是 v1.0.4 的已知问题，v1.0.4.1 起已修复；请确认 mods 中使用 `createplatformbroadcast-1.0.6-beta-2.jar` 并移除旧 jar。
- 非 OP 无法保存/触发：请让 OP 在 GUI 中打开“允许非 OP 操作”。
- 自定义 WAV 不生效：检查路径为运行目录下 `config\stationbroadcast\start.wav` / `end.wav`，且为可解码的 PCM WAV；损坏文件会自动回退。

## 许可

MIT，见 `LICENSE`。
