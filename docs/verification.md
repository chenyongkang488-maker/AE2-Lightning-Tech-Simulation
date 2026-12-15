# 验证记录

## 0.2.3 前置兼容（2026-12-15）

[测试矩阵和客户端验收](releases/0.2.3-verification.md)包括初次验证的 11 组前置组合，以及收尾修复后的 177 项 JUnit、5 组各 613 项必需 GameTest 和两个 NeoForge 版本的客户端验收。

## 0.2.0-alpha.7 矩阵外环和亚空间动画（2026-10-07）

69 项 JUnit 与 224 项必需 GameTest 通过；两种矩阵实时强度、爆发电弧、流动光束、核心收缩展开及一次性音效在窗口模式验收。详情见 [本次记录](releases/0.2.0-alpha.7-verification.md)。

## 0.2.0-alpha.5 前置兼容同步（2026-10-06）

稳定版兼容修复同步到激光/粒子开发分支。64 项 JUnit、四套新旧/混合前置组合与一套最低加载器环境的 221 项 GameTest 全部通过；客户端验收线圈共享 G 键配置、七行滚动、扳手切换及电磁炮原生设置。声明放宽为同一主要版本系列，未来版本单独区分为允许安装与已实测。完整版本矩阵、回归复现和构件校验见 [本次记录](releases/0.2.0-alpha.5-verification.md)。

## 0.1.1-beta.1 开源发布准备（2026-10-03）

完成 qiqi 署名、拆分许可打包、可移植构建及双语文档/反馈模板。20项 JUnit 与153项必需 GameTest 通过；独立源码目录完整构建的两个 JAR 与发布文件逐字节一致。结果与验证范围见 [本次记录](releases/0.1.1-beta.1-verification.md)。GitHub CI 配置已准备，托管运行尚未执行。

## 0.1b桌面模组导出（2026-10-03）

构建与模组元数据版本均为0.1b，功能沿用alpha.14。`0.1b-release.log` 的153项必需 GameTest 通过；最终 `0.1b-export-build.log` 构建成功，20项 JUnit 无失败/错误。全部运行资源与最终JAR逐字节一致，未捆绑游戏本体或前置模组类。

桌面导出单个模组文件：`C:\Users\26672\OneDrive\Desktop\AE2-Lightning-Tech-Simulation-0.1b.jar`，683830字节，SHA-256 `4d7d394e81fa36dd000946c18f9a757e9cb46d1ba044bc09883c05e51bb7dc25`，与构建产物一致。记录见 `docs/releases/0.1b-desktop.json`；Git标签为 `v0.1b`。

## 0.1.0-alpha.14（2026-10-03）

最终 `build runGameTestServer` 和 `build runGameTestServer -PcropTests -PmekTests` 均退出0、BUILD SUCCESSFUL，各153项必需 GameTest 通过；20项 JUnit 无失败/错误。日志：`build/verification/alpha14-base-release.log`、`alpha14-crop-mek-release.log`。首次 `manufacturing-red.log` 的5项新增检查均在旧工作台配方下失败，修复后 `manufacturing-green.log` 通过。

18项制造配方实际由固定版本 AE2LT 2.1.0 的原生 serializer 加载；空白水晶使用闪电模拟室，其余使用闪电装配室，每次产出1个。检查真实三格模拟室库存及九格装配室库存、64件材料、缺少任一材料拒绝、指定 FE/HV/EHV 成本。精准采集检查实际存储附魔，允许改名及额外附魔；普通书、无关附魔书和精准采集工具均拒绝。原生配方网络 round-trip 保留自定义材料判定，提供器展示堆栈带精准采集附魔。

独立只读审查逐项核对文档、权威生成源与18份JSON的材料、数量、FE、电压及闪电数量，没有发现需要修正的缺陷；核对已安装前置字节码的网络及配方查看器材料处理。基础、线圈、多方块生成脚本共用制造入口，四份脚本语法检查通过。名称及双语线圈指南已更新，物品、方块、配方和存档ID保持不变。

216个资源与最终 JAR 逐字节一致，163个资源 JSON 可解析；21个 Blockbench 工程、24个内嵌 PNG、20个模型保持通过。名称、18项配方和附魔材料均打包；测试配方与前置类未捆绑。此次没有新的客户端手动查看器或机器操作，验证范围为服务器配方集成及网络同步。

已安装 `D:\mc\.minecraft\versions\OverloadSim-Test-1.21.1\mods\overload_sim-0.1.0-alpha.14.jar`，683831字节，SHA-256 `7a913c0bf4c79aa47801f93306f0324a3d13f80f99e68b231537f3a3dd52fc78`。alpha.13保存在 `addon-backups\20261003-001535`，旧包哈希与安装前一致；其它13个模组及共70个前置/设置文件哈希未变。记录见 `docs/releases/alpha14-install.json`。Git回滚标签为 `v0.1.0-alpha.14`；重新启动PCL测试实例加载。

## 0.1.0-alpha.13（2026-10-02）

最终 `build runGameTestServer` 和 `build runGameTestServer -PcropTests -PmekTests` 均退出0、BUILD SUCCESSFUL，各148项必需 GameTest 通过；20项 JUnit 无失败/错误。日志：`build/verification/alpha13-base-release.log`、`alpha13-crop-mek-release.log`。可选环境实际加载用户安装版本的 Mystical Agriculture 8.0.28、Cucumber 8.0.16、Mekanism 10.7.19.85；基础环境不要求这些模组。

首次 `crop-compatibility-red.log` 复现通用作物、模组耕地和神秘农业无法绑定。新增测试覆盖实际神秘农业钻石作物的绑定和 Java 成熟采收精华、种子副产物、混合生长阶段、成熟火把花与幼苗同档案、瓜茎果实、十次培养、缓存失效后的档案恢复、两种真实机器生产、显式产物覆盖、自然雷政策优先、黑名单、混种不消耗和只读诊断。

只读代码审查的四项问题均先加入测试复现（`crop-review-red.log`），再修复并通过：幼年瓶子草无需上半部分；双格作物一次性无掉落移除；成熟状态适配器统一接收来源默认状态，保存后采收映射保持一致；先尊重 NeoForge 明确的土地支持/拒绝决策，再处理默认决策的类别、标签和存活检查。稳定水晶 Data Component 格式、旧 API 和显式配方优先级保持兼容。来源耕地等级、crux、环境奖金及植株方块实体/NBT 不由自动适配复制，作者可通过配方和输出 API 控制。

216个资源文件与最终 JAR 逐字节一致，163个资源 JSON 与作者示例可解析；21个 Blockbench 工程、24个内嵌 PNG、20个模型校验通过。版本及作物标签、指南已打包，测试配方和前置模组类未打包。此次使用服务器自动测试，没有进行新的客户端手动操作。

已安装 `D:\mc\.minecraft\versions\OverloadSim-Test-1.21.1\mods\overload_sim-0.1.0-alpha.13.jar`，674021字节，SHA-256 `cc6c44ce5f6a96b9b9bf494a206e4fce6bb7893c92582747611443f1870bc71e`。alpha.12保存在 `addon-backups\20261002-225857`，其SHA-256与安装前一致；其它13个模组及共70个前置/设置文件哈希未变。完整安装记录见 `docs/releases/alpha13-install.json`。Git回滚标签为 `v0.1.0-alpha.13`；从PCL重新启动测试实例即可加载。

## 0.1.0-alpha.8（2026-10-01）

最终 `build runGameTestServer -PmekTests` 和 `build runGameTestServer` 均退出 0、BUILD SUCCESSFUL，各 56 项必需 GameTest 通过；8 项 JUnit 无失败/错误。日志：`build/verification/alpha8-mek-release.log`、`alpha8-no-mek-release.log`。资源 86 个 JSON 均可解析，JAR 版本、水晶概率、仅客户端注册的滚轮 Mixin 和可选前置类未捆绑均已检查。

首次回归 `lightning-scroll-red.log` 在旧代码中复现 5 项新增 GameTest 失败及 3 项新增 JUnit 失败。普通创造模式真实雷击在旧代码中可以绑定；被取消的 EntityStruckByLightningEvent 则被注册与处理器同时过滤。修复后接收已取消的真实命中事件，不清除取消状态、不要求伤害，保留 BeforeBinding 扩展取消能力。约 28.14% 的确定性随机结果在旧 10% 配方下失败、33% 配方下成功；数据包省略概率默认 33%，显式自定义概率保持有效。真实闪电 tick 检查命中、副手最近生物绑定、创造玩家生命不变、同雷多 tick 去重、另一道人工雷培养。

线圈主手 Shift＋滚轮正反向循环八种用途；服务端校验潜行、存活非旁观玩家、当前快捷栏槽、核心/启用的扳手模块、步数和无打开容器。测试覆盖正反向环绕、设置及 FE 保留、失效/卸下模块与核心、迟到槽位、非法步数、副手和界面场景拒绝。物品提示及操作栏显示用途，中英文指南和资源生成脚本同步。

只读复核发现并修正：原版 MouseHandler 在 NeoForge 滚轮事件前已进行整数过滤，改为客户端原始输入入口接管，遵循灵敏度及离散滚轮选项；清空被接管的原版滚动，防止 Shift 松开后误切快捷栏；按玩家和槽位维护余量，避免服务器同步替换 ItemStack 时丢失余量；旁观模式保留原版输入。单元测试覆盖原始四次 0.25、混合小数及整步、正反向、超时/重置、无效输入及步数限制。最终复查没有未解决的功能问题。载荷协议更新为 2，客户端和服务端需一起更新。

本轮没有继续电脑控制，没有启动新客户端或实测鼠标/触控板操作。客户端 Mixin 的目标方法和字段已对照固定版本源码，编译与打包已验证；服务器测试不覆盖实际客户端注入及输入，需要游戏内联调。

已安装 `D:\mc\.minecraft\versions\OverloadSim-Test-1.21.1\mods\overload_sim-0.1.0-alpha.8.jar`，313404 字节，SHA-256 `386629BD18193F0F230603483CC26E833F49E36D6318F6CB3DD64CF6E41DD86B`，与构建产物一致。alpha.7 备份于 `addon-backups\20261001-122354`；其余 10 个前置/测试模组 hash 未变。运行中的游戏需重启才能加载；上一版 Git 标签 `v0.1.0-alpha.7` 可供回退。

## 0.1.0-alpha.7（2026-10-01）

最终 `build runGameTestServer -PmekTests` 和 `build runGameTestServer` 均退出 0、BUILD SUCCESSFUL，各 50 项必需 GameTest 通过；4 项 JUnit 无失败/错误。日志：`build/verification/coil-mek-release.log`、`coil-no-mek-release.log`。普通运行不包含通用机械，验证可选依赖缺失时仍能加载独立服务器。

新增检查覆盖：线圈原生 hub 武器页识别与主副手优先；电磁炮行为保留；原始手持物品绑定、非法配置与迟到包拒绝；alpha.6 五字段配置读取；扳手默认关闭、无需拟态前置、开关及卸下核心/模块即时失效；已开始的引雷释放和直接引雷入口都被阻止；真实 AE 驱动器旋转及拆卸返还内部存储元件。通用机械检查真实右键侧面配置、私有机器权限、八种用途的原生工具能力、旋转、清空及准确掉落、右键拆卸、延迟网络创建后切换管道连接。临时配置器代理不会在实际线圈持久化任何通用机械组件。

只读复核提出两个问题并已修正：兼容桥接避免持久化可选模组组件；延迟管道断言之前不能提前结束 GameTest。最终两种环境重新验证后通过。GameTestServer 的玩家缓存仅在测试服务器启动时补齐，生产服务器不被修改。

Blockbench 工坊 0.3.0 在桌面应用内绘制并导出：47 元素水平悬浮线圈，两层 32×32、八帧白芯粉色汇聚电弧，七个 16×16 原版模块外壳变体。预览为 `art/resonance_coil_preview.png` 和 `art/coil_modules_preview.png`。模块外壳、嵌入基底及预览保留上游 CC BY-NC-SA 3.0；原创线圈与电弧 MIT，署名随 JAR 打包。JAR 内模型、七个配方/图标、版本和许可证均校验，未捆绑 AE/Mek/闪电科技前置类。

客户端成功加载到开发存档，实际看到线圈进入原生设备界面：原生状态区、模块列表及滚动到末尾的设置区，包括精准采集、扳手模式和用途。用户按物理 Esc 停止电脑控制后，没有继续 UI 操作。新增扳手模块的客户端点击、换手电磁炮画面与 PCL 启动后的完整手工交互仍待人工联调；服务器对应操作已有上述自动测试。

已安装 `D:\mc\.minecraft\versions\OverloadSim-Test-1.21.1\mods\overload_sim-0.1.0-alpha.7.jar`，301412 字节，SHA-256 `02A490FBC523F51A49E3BF0096CF20A3F5EA0AAE2EB9B6ED85F10D2735351C14`。alpha.6 备份 `D:\mc\.minecraft\versions\OverloadSim-Test-1.21.1\addon-backups\20261001-114803\overload_sim-0.1.0-alpha.6.jar`；其余 10 个前置/测试模组 hash 未变。运行中的游戏需重启后加载新 JAR。Git 回滚标签为 `v0.1.0-alpha.7`。

## 0.1.0-alpha.5（2026-09-30）

`scripts/build.ps1 -GameTests` 退出码 0，BUILD SUCCESSFUL；4 项 JUnit 测试无失败/错误，28 项必需服务器 GameTest 全部通过。最终日志：`build/verification/alpha5-final.log`。水晶世界显示同步先在旧实现中失败，再修复；用户要求六面玻璃后，玻璃碰撞回归先在开放框架中按预期失败，再加入与玻璃模型对应的薄层碰撞。

Blockbench 内生成并保存两个可编辑分层工程：16×16 灰白/粉彩水晶及 12 帧独立闪电；粉白模拟室框架与六面玻璃。静态模型导出 30 个元素，工程额外保留两个禁止导出的水晶/闪电预览面。六个玻璃元素各有两面、完整 UV 和有效贴图引用；玻璃贴图 184/256 像素完全透明，其余为边框与反光。PNG 与工程内嵌贴图、最终 JAR 中贴图逐字节一致。

开发客户端实际显示六面玻璃、空机与有水晶机器，透过玻璃仍能看见悬浮旋转水晶与四角电弧。世界显示已复核客户端重启和在界面关闭时使用开发命令清空水晶槽；清空后水晶与电弧消失。预览保存为 `art/chamber_preview.png`、`art/crystal_preview.png` 和 `art/chamber_ingame_preview.png`。Blockbench 保持打开最终工程。完整 GUI 搬运、多人同步、不同显示设置及长期联调仍遵循下方测试边界。

只读审查发现并修复了电弧背面剔除和方块物品第一人称变换继承问题；最终复查无未解决的重要问题。原水晶轮廓遵循上游 CC BY-NC-SA 3.0 素材许可，署名与许可说明已随 JAR 打包；原创代码、框架和电弧保留 MIT。JAR 未捆绑前置类。

已安装 `D:\mc\.minecraft\versions\OverloadSim-Test-1.21.1\mods\overload_sim-0.1.0-alpha.5.jar`，172517 字节，SHA-256 `61607C14BC8E137C618550E36EB4DF06157264C533B00910C8BC2510D8330262`。中间 alpha.4 测试包备份于 `addon-backups\20260930-234241`；alpha.3 在 `addon-backups\20260930-232912`。其他 10 个前置/测试模组哈希保持不变。

## 0.1.0-alpha.3（2026-09-30）

最终 `scripts/build.ps1 -GameTests`：退出码 0，BUILD SUCCESSFUL，4 项 JUnit 测试无失败/错误，26 项必需服务器 GameTest 全部通过。日志：本机 `build/verification/alpha3-check.log`。三个新增回归测试先在 alpha.2 中按预期失败，分别复现缺少四格升级库存、普通手持卡插入和待机充电；修复后全部通过。Shift 点击测试还复现了原有搬运方法一次只填入一个空槽，改用 AE2 原生语义槽搬运后通过。

新增检查覆盖：四个独立卡槽，每槽一张；普通手持卡右键装入并保留超出数量；普通右键的创造模式插卡不扣手持物；卡片随机器拆除掉落；旧堆叠卡槽的组件和其他槽位保存、迁移与重复加载；待机逐 tick 充电、充满停止与失去供电停止；加工中继续充电并保留速度快照；Shift 点击装入全部卡并取回；自动化遵守整合包卡数量上限及拒绝不支持的升级。已有生产检查继续核对实际批次支付的 FE/HV，避免持续充电干扰费用断言；有限 AE 电池检查标准换算和重复目标请求不重复扣电。

所有资源 JSON 可解析，四张 PNG 与 Blockbench 内嵌纹理一致；JAR 版本为 alpha.3，包含升级库存实现和 AE2 原生界面资源，不捆绑前置模组类。本轮未继续电脑操作，四格升级栏使用已安装 AE2 的原生 UpgradesPanel、升级槽图标和可用升级提示，尚未进行新的游戏内画面复核。

独立只读代码审查未发现具体缺陷；复核了原生搬运、所有插卡路径的配置上限、旧卡组件迁移与掉落、持续充电顺序及生产费用分离。

已安装到 `D:\mc\.minecraft\versions\OverloadSim-Test-1.21.1\mods\overload_sim-0.1.0-alpha.3.jar`，159979 字节，SHA-256 `195DAF736EAA903C7D760DDD4D9CAD47795E8E2B66D8C0C821B814826DFA37A3`，与构建产物一致。旧 alpha.2 保存在实例 `addon-backups\20260930-221240`，其余 10 个前置/测试模组哈希保持不变。运行中的客户端需重启后加载新 JAR。

## 0.1.0-alpha.2（2026-09-30）

最终 `scripts/build.ps1 -GameTests`：BUILD SUCCESSFUL，4 组 JUnit 测试无失败/错误，20 项必需服务器 GameTest 全部通过。日志：本机 `build/verification/alpha2-check.log`。新增与更新的检查包含：人工雷第十次培养完成、副手人工雷记录与同雷去重、原闪电收集器实际接收人工雷后绑定、青色百分比与紫色阶段提示、四份操作仅使用四个 HV、仅有 EHV 时不生产、无外接 FE 时从网络生产，以及有限 AE 电池按标准比例扣除 500 AE 得到 1000 FE，重复补充请求不重复扣电。

在独立开发存档副本中实际打开主界面、输出面配置、切换方向并返回；库存与右上角升级槽恢复正常。完美水晶提示显示青色 100.0% 和紫色阶段，AE2 的 G 键提示只出现一次。主界面已采用原生 AE2 面板、工具栏与升级面板。最后将输出面按钮改用原生带边框的开关图标并重新构建。中文二次人工检查被用户停止，随后按用户“直接更新”要求完成安装，不继续电脑操作。

独立代码审查未发现具体功能缺陷。频率界面往返、中文布局与更多 GUI 缩放比例仍未在本轮人工复核；保留原有频率接口。原 alpha.1 已支付任务继续使用保存的快照；旧退款记录仍按 EHV 返还，新任务和新退款使用 HV。长期无线网络、多人与复杂生物掉落仍需后续联调。

## 0.1.0-alpha.1（历史记录）

2026-09-30，本机 Java 21.0.12.1、Gradle 8.8、NeoForge 21.1.252。最终命令 `scripts/build.ps1 -GameTests`：BUILD SUCCESSFUL；JUnit 4 组测试，0 失败/错误；服务器 15 项必需 GameTest 全部通过。日志保存在本机 `build/verification/release-check.log`。

## 游戏测试覆盖

| 检查 | 结果 |
|---|---|
| 24 个粗铁块绑定并全部消耗 | 通过 |
| 混入一个粗铜块不消耗材料 | 通过 |
| 水晶组件保存/读取与完美水晶身份规范化 | 通过 |
| 拆除未完成批次不会提前掉落已抽取产物 | 通过；曾复现漏洞，再修复 |
| 小麦绑定消耗植物、保留 24 格耕地 | 通过 |
| 人工雷不培养，自然雷第十次完成 | 通过 |
| 原收集器同时接受原水晶与模拟水晶 | 通过 |
| 副手记录最近生物、同雷去重、下一道雷培养 | 通过；使用固定随机种子覆盖 10% 成功路径 |
| 真实 ME 网络、Thunderbolt 存储、四并行和准确 FE 费用 | 通过；含已有物品的九个部分占用输出槽 |
| 128 件配方产物拆栈后可保存/读取 | 通过；曾复现超大 ItemStack 持久化问题，再修复 |
| 水晶槽实例被替换时不消耗绑定方块 | 通过；曾复现事务身份不一致，再修复 |
| 箱子只能接受两件时机器准确保留八件 | 通过 |
| 不兼容的部分占用输出槽不启动、不扣费 | 通过；先复现失败，再修复容量检查 |
| 只剩一件输出空间时四并行降为一份费用 | 通过；先复现失败，再修复容量检查 |
| 多产物先补同类栈再使用空槽，检查与实际插入一致 | 通过；先复现失败，再修复插入顺序 |

JUnit 验证 0/1/2/32 矩阵并行、非法数量、加速下限、概率/半径边界与批量费用溢出。生产集成测试发现并修正了缺失的 AE2 节点 capability；实际运行还发现 Mixin 专用包内不能包含普通桥接类，现已分开。

## 资源与客户端

Blockbench 5.2.1 内加载本地素材插件、生成工程、绘画完美水晶高光，保存 PNG 与 bbmodel。四张 PNG 与 bbmodel 内嵌纹理的 SHA-256 一致。构建 JAR 包含四张贴图、17 个档案、39 个配方及 GuideME 页面，不包含前置模组代码。

开发客户端两次成功启动到主菜单，加载本模组资源；GuideME 扫描到了本模组页面和 item_ids。第一轮发现导航父页面不存在，已改为 AE2 的实际 machines 索引，第二轮无本模组导航错误。

前置 AE2LT 2.1.0 本身仍有 `extendedae:config` 配方条件未安装以及 `overloaded_power_supply` 资源缺失的日志；这些不是本附属模组新增的数据，服务器测试继续通过。此版固定依赖版本，尚不宣称支持其他 AE2LT 分支/版本。

## 尚待人工联调

- PCL 实例中的完整游戏操作、模拟室界面和长按 G 的交互。
- 无线过载控制器跨区块/跨存档的持续生产、多人权限和断线重连。
- 长期存档重启、坏数据包输入与复杂模组生物战利品。
- 动态生物战利品和 Java 产物提供器暂只要求一个空输出槽；大批次可能加工完后等待输出空间。显式配方按最坏掉落量限制并行。
- 原生 AE2 按需自动合成和 KubeJS 专用 API 均未在本原型实现；现有物品接口、稳定水晶组件及 Java/数据包 API 可以作为后续基础。

这是一版可安装的 alpha 原型，适合在预备的测试实例试用，不作为长期生产整合包的最终版本。

## 2026-10-01 多方块开发检查点（alpha.9 尚未交付）

最终源码检查：常规依赖与加载通用机械 10.7.19.85 两种环境均通过 **79 项 GameTest、12 项 JUnit**。记录为 build/verification/multiblock-final-source-green.log 和 multiblock-final-source-mek-green.log；两次 Gradle 均以 BUILD SUCCESSFUL、退出码 0 结束。

覆盖五种外尺寸、五面玻璃和空气内部、重复模块拒绝、准确 HV/EHV 费用、满配 49 水晶 / 38 tick / 100352 铁锭、持续 AE 转 FE、原版过载接口导出、1024 数量缓冲、正常堆叠取出及陈旧请求拒绝、控制器物品保存、已付款任务暂停/恢复。

独立代码审查后补充了移除方块不会复活或覆盖替换物、原玻璃材料的拆除掉落、跨区块旧成员恢复与重试、稀疏水晶公平轮转、未付款任务缩小结构校验、资源重载及旧进程缓存失效、已付款结果保持、AE 频道要求、移除接口立即停止导出、事件类型分离、旧模拟室镐挖标签和停机特效等回归检查。11 项初始回归先复现失败，修复后通过；跨进程缓存回归也在移除会话标识时失败，恢复标识后通过。

当前 Blockbench 本地绘图插件停在原生文件访问许可窗口，等待用户手动处理。多方块 PNG/Java 模型尚未从 Blockbench 导出，客户端视觉验收和 alpha.9 JAR 打包安装尚未完成。两份绘图 JavaScript 的语法检查通过，不等同于导出或视觉验收。

PCL OverloadSim-Test-1.21.1 的 11 个模组与开工前 SHA-256 全部一致，附属模组仍为 alpha.8。多方块资产与客户端检查完成后才替换该附属模组；未创建 alpha.9 发布标签。

## 2026-10-01 alpha.9 交付检查

用户手动允许 Blockbench 文件访问后，从原生工具菜单执行绘图。17 个可编辑工程、18 张内嵌 PNG、16 个运行时零件模型通过 `scripts/verify-multiblock-resources.py` 校验。玻璃工程使用 16×16 UV；导出 PNG 字节与工程内嵌纹理一致。两份 Blockbench 绘图 JavaScript 的语法检查通过。

开发客户端原生操作验证了 5³ 成型结构、25 个水晶、七个 T3 效率模块及过载/熔炼模块，实际周期 62 tick。确认五面玻璃、平滑框架、四角线圈、悬浮水晶及工作电弧正常显示。控制器界面调整为 352×240，在 854×480 窗口完整显示标题、输入、输出和玩家背包；输出数量 1024 可见，左键取出 64，右键取出 1，剩余数量准确；分页及帮助按钮打开多方块指南并返回正常。在线 FE 持续补充到 2,000,000。截图保存在 `art/verification/multiblock-ui.png`、`multiblock-guide.png`、`multiblock-working.png`。

两次客户端均正常保存并关闭，Gradle runClient 退出码 0。最终导出资源及界面修改后的 `build test runGameTestServer -PmekTests` 成功，79 项必需 GameTest 全部通过，12 项 JUnit 无失败或错误；日志 `build/verification/multiblock-release-alpha9.log`。常规依赖环境的同一服务器源码此前也通过 79 项 GameTest。新资源未增加本模组缺失模型或指南加载错误，保留前置模组已有日志提示。

最终运行 JAR 为 466,208 字节，SHA-256 `364ad14da5cd8df975b141716b2ececae5953ebb451dd6ff1e5267c0333c6362`。53 份相关模型、方块状态、物品模型及纹理与源码资源逐字节一致，包含多方块控制器、策略和中英文路径的指南，未打入前置模组类。

`scripts/install-test.ps1` 将 alpha.9 安装到 `D:/mc/.minecraft/versions/OverloadSim-Test-1.21.1/mods/`，实例中只保留一个本附属模组版本。alpha.8 移入 `addon-backups/20261001-164652/`，与安装前哈希一致。十个前置/其他模组和 46 份设置/配置文件全部保持原哈希，用户 Java 及内存设置未变。安装文件与构建文件 SHA-256 一致。

本轮原生操作位于独立开发存档，PCL 实例完成安装与文件校验；未替用户修改 PCL 存档或启动其世界。长期跨区块无线生产、多人权限及更多第三方配方仍需后续整合包测试。

## 2026-10-02 alpha.10 交付检查

多方块外观与控制器 UI 已重做。顶部必须整面使用模拟室框架，四个侧面仍使用聚能石英玻璃；旧玻璃顶结构需要更换顶部材料，原库存、输出缓冲及已付款任务保留。成型后的横梁、竖柱、顶盖及原版过载接口采用统一粉白外壳，玻璃取消逐块边框。工作时显示旋转、浮动及纹理流动的立体像素球，普通粉色、熔炼橙色；取消火焰，保留四角线圈电弧和过载电环。黑色控制器屏幕显示动态粉色心电图，待机为平线。

原生 Blockbench 完成 21 个可编辑工程、24 张内嵌 PNG、20 个运行时模型，导出纹理与工程内嵌字节一致，16 帧动画与模型 JSON 校验通过。最终 JAR 的 198 份资源与源码逐字节一致，未包含前置模组类。独立审查发现回收按钮生命周期问题；原生客户端先复现，随后修正为一次注册的 AE IconButton。额外发现禁用 AE 槽会丢弃隐藏水晶的同步，新增回归 GameTest 先失败后通过，改为只隐藏槽而保留同步。

最终检查通过 **19 项 JUnit、81 项必需 GameTest**，无失败或错误；常规依赖环境记录在 `build/verification/visual-final-green-base.log`，可选通用机械环境及最终构建记录在 `visual-release-final.log`，均退出码 0。四角线圈布局测试覆盖 3～7，保证线圈位于球体上方且彼此不重叠。

实际开发客户端验证 3×3、4×4、5×5、6×6、7×7 五种水晶栏，中央进度条、四页输出、无 HV/EHV 总数及收窄背包面板，在 854×480 窗口完整显示。首次打开和反复切换回收视图只有一个按钮，缩小结构后第 49 槽水晶成功取回，保存重启后保留。普通/熔炼/过载效果、停机隐藏球体、待机平线、冷启动及 F3+T 资源重载均检查正常。截图保存在 `art/verification/alpha10-ui-3x3.png` 至 `alpha10-ui-7x7.png`、`alpha10-recovery-green.png`、`alpha10-orange-overload-orb.png` 和 `alpha10-seamless-roof.png`。

四台独立 7³ 模拟室、每台 49 个水晶同时工作，本机 i5-12400F / RTX 3060 Ti，854×480、垂直同步开启的场景中，两次 F3 观察均为 60 FPS，服务器约 2.9 ms/tick；见 `alpha10-four-machines-fps.png`。这是有界场景检查，不代表复杂整合包的普遍性能。客户端正常保存关闭，Gradle runClient 退出码 0，日志 `visual-delivery-client.log`。方案中的可选独立半透明外晕和亮度呼吸尚未实现，现有球体为全亮动画表面。

最终运行 JAR 为 **531,646 字节**，SHA-256 `096012baa8cb453a410db330c38bab87e24e32b2e704e2bc0821cf8f799bb6c4`。已安装到 PCL 的 `OverloadSim-Test-1.21.1/mods/overload_sim-0.1.0-alpha.10.jar`，与构建产物哈希一致。alpha.9 保存在 `addon-backups/20261002-025906/`，备份哈希与安装前一致；另外十个模组及 46 份启动器/游戏设置与安装前哈希全部一致。未改动 PCL 存档，用户重启测试实例后即可加载新版本。

## 2026-10-02 alpha.11 兼容性检查

七项兼容性、交互和外观修订已实现。完成时结算、实际换晶中断、旧付款退款、FE 信用、外部模板保护、18种玩家限定掉落、生物规则/刷怪蛋、矿物标签与真实数量、常驻光球、五格实际光照及 L 型转角均有回归覆盖。最终检查 **20项 JUnit、121项必需 GameTest** 在常规与通用机械10.7.19.85环境均通过（compatibility-final-base.log / compatibility-native-osmium-green.log）。诊断及规则优先级先复现失败再修复；实机额外发现粗矿与粉末标签假冲突，专门加入回归并修复。

原生 Blockbench 导出21工程、24内嵌PNG和20模型，字节/JSON/动画/转角边缘校验通过。原生客户端检查3～7尺寸、7³四向角部、前视无遮挡球体、换晶、重载和断电夜间常驻光球；熔炼橙色及过载效果保留。通用机械环境实际产物包含幻翼膜、凋灵之星、龙蛋/龙首/龙息、三种坚守者产物、红石/青金石、下界合金碎片及锇锭。人工召唤闪电通过采集器上方避雷针成功消耗24粗锇块并记录 `overload_sim:auto/mineral/c/osmium`，explain/audit均运行成功。客户端正常保存退出，日志 compatibility-client-final.log；截图见 screenshots/alpha11。

原生 Shift+鼠标组合及远处无线接口整链路未手动复测，采用真实菜单 quickMove、外部 capability 输入不可提取、原版接口出口的 GameTest 覆盖；普通点击实机已验证。长期跨区块、多人与任意第三方死亡代码仍需整合包联调。前置 AE2LT 自带的 missing overloaded_power_supply / ExtendedAE 条件资源错误仍存在；本模组与测试夹具资源无对应加载错误。独立审查与最终交付记录见下方。

一次独立整分支审查后，新增四个回归先复现失败，再修复：未知产物造成整个控制器BE加载失败、无标签的JSON档案冷启动停机、冲突档案误消耗绑定材料、Java规则不能覆盖自动标签。完整 BlockEntity.loadStatic 路径现保留水晶、能源、缓冲与原始任务NBT，缺物品时暂停，主动换晶仍可退旧预付费用。最终 **20项JUnit、125项GameTest** 在常规与Mek环境均通过，记录 compatibility-review-green.log / compatibility-review-release-mek.log（exit0）。无第二轮审查、无遗留Minor。资源/样例/依赖检查通过：213份资源逐字节一致，6份作者JSON可解析，没有夹具JSON或打入前置类。光源本版固定亮度6，约五格范围已验证；可调亮度选项延后。

最终JAR **643,639字节**，SHA256 `de1450a4daa2904d08c957fa45fbb1936df83984d5b07b301124fa201a568ddc`，已安装 `D:/mc/.minecraft/versions/OverloadSim-Test-1.21.1/mods/overload_sim-0.1.0-alpha.11.jar`，安装哈希与构建一致。alpha.10备份位于 `addon-backups/20261002-165440/`，与旧版原始哈希一致。另外10个模组与46份设置文件和紧邻安装前的快照全部一致。PCL存档未修改；开发世界保存/退出正常。本地保留 `codex/simulation-compatibility` 与 `v0.1.0-alpha.11` 标签；未推送或合并。作者入口见 compatibility-api.md 与 examples/compatibility。

## 2026-10-02 alpha.12 粒子修复

定位到 Blockbench 视觉重做导出时漏写 `textures.particle`；方块表面纹理存在，但原版粒子材质解析为 missingno，导致落地、挖掘和破坏时出现紫黑粒子。补齐多方块模型的粒子引用，普通模拟室也统一使用已有的不透明白色外壳 PNG，并同步修正两份视觉导出脚本。几何、UV、动画和生产逻辑未改动。

修改前的白色粒子检查在 16 个实体方块模型上失败，修改后全部通过；纹理透明度为 255，RGB 最小值均超过 210。21 份 Blockbench 工程、24 份内嵌 PNG、20 份运行模型及 JSON 校验通过。`build test` 退出码 0，20 项 JUnit 无失败或错误；JAR 内 213 份资源与源码逐字节一致。开发客户端启动到独立存档后，用户实测反馈“正常修复了”；未完成自动化落地和破坏截图验收。本次只更改客户端资源，未重复服务器 GameTest。

alpha.12 JAR 为 644,061 字节，SHA256 `e13a4303f41477580ff91832c9a6062141fd313ebaeba753755601a7818ed3fb`。已更新 PCL 测试实例，alpha.11 备份位于 `addon-backups/20261002-182637/`，备份与旧版哈希一致；另外 10 个模组及 40 份配置/启动器文件与安装前快照一致。安装记录见 `docs/releases/alpha12-install.json`，构建记录见 `build/verification/particle-alpha12-build.log`。


## 2026-10-05 alpha.3 平滑约束器与自动搭建

新增通用服务器搭建事务和八种激光/粒子设备、原多方块模拟室的适配器。模拟室可选外尺寸3..7，保留合法底面升级、接口及材料别名；计划检查所有壳体和内部空格，使用两个结构索引，背包/副手优先，宿主活动AE网络补齐。保护取消、AE实际短提取、退款拒收和背包满的材料守恒均通过真实网络与放置事件测试，关闭菜单、替换宿主和重复点击也有覆盖。

最终服务器改动通过49项JUnit和210项必需GameTest、版本与构建检查（automatic-construction-final-green.log，exit0）。48个激光设备/朝向组合、20个模拟室尺寸/朝向组合由真实搭建覆盖。最初一个测试撞到夹具隐形顶边界，诊断确认minecraft:barrier后将测试原点下移一格；没有修改生产代码以绕过障碍。材质/工具提示的客户端修正后，test、verifyReleaseVersion和build再次成功（automatic-construction-client-fix-build.log）。

原生客户端在独立开发世界、854×480窗口及Mek/神秘农业/应用通量可选环境检查。实际按钮搭建约束器97个部件并成型；模拟室从3循环到5，搭建97个部件并自动切换25个模板槽。工具提示显示背包/AE规则和结果，激光按钮重复提示已实机复现并修正。球壳跨四个区块，半径3.3、三条连续粉白肋与粉色槽、原控制器和端口均显示；未充能端口移除后立即恢复普通壳体方块。F3+A区块重建、F3+T资源重载、远离约600格再返回后的完整加载均正常恢复。

原生截图最初显示背面环肋被玻璃深度遮挡，追踪到共享透明缓冲在切换光束缓冲时提前提交。注册固定透明缓冲后，同视角确认三条完整肋；其它模组已注册同缓冲时复用它，释放未使用的新缓冲。mesh几何和服务器资源策略未改。两次客户端正常保存关闭，runClient退出0；最终日志automatic-construction-client-green.log。前置AE2LT仍有既有ExtendedAE条件配方与指南索引提示，本模组未新增对应资源错误。没有宣称大型整合包性能或多人跨权限插件已实测。

预览见art/previews/laser-smooth-receiver.png、laser-auto-build.png、simulation-auto-build.png。Java与整合包作者入口见docs/construction-api.md、laser-particle-api.md与multiblock-api.md。独立只读审查记录见docs/reviews/2026-10-05-smooth-receiver-autobuild.md。最终集成构建、PCL安装哈希和旧版本备份在交付记录中保存。

主工作区集成后的可选Mek/神秘农业/应用通量环境再次通过49项JUnit与210项GameTest、版本和构建（automatic-construction-integrated-green.log，exit0）。资源/独立JAR检查通过。最终951,821字节JAR的SHA256为`0373818ed3f4ca391b0c984116cef613de8c0e0c88216be08d829c904c3e59e2`，已安装OverloadSim-Test-1.21.1；alpha.2备份位于`D:/mc/.minecraft/versions/OverloadSim-Test-1.21.1/addon-backups/20261005-004238/overload_sim-0.2.0-alpha.2.jar`。另外13个模组和49份配置/PCL/选项文件与安装前哈希一致。安装记录见docs/releases/0.2.0-alpha.3-install.json。


## 2026-10-06 alpha.6 像素反应堆

高能激光发射器成型外观使用阶梯陶瓷外壳、八组矩形装甲、同心亮粉导光环和中央芯。Blockbench 原生绘图保留原图集上部，五分组模型与 Java 网格一致。原版 entity emissive 材质仍有方向光，窗口实测后改用无方向光的原版 opaque beacon 材质及固定缓冲；正面、侧面、背面、拆解恢复、可选 AE 接口和发射光束已实机确认。最终验收保持窗口模式，独立开发世界正常保存退出。

66 项 JUnit、221 项必需 GameTest 通过，主开发分支集成后构建与 66 项 JUnit 再次通过。资源、原生工程、许可和独立 JAR 检查通过。已安装到 OverloadSim-Test-1.21.1，991028 字节，SHA256 471df208911de03ec5d41d2decf0cfe373c4f5c94892b9662d1c96c724d4b492；alpha.5 在 addon-backups/20261006-232537/，其余 13 个模组及 57 份设置文件哈希未变。

预览见 art/previews/laser-emitter-reactor.png。详细记录见 docs/releases/0.2.0-alpha.6-verification.md 和 0.2.0-alpha.6-install.json。沿用 alpha.5 前置兼容范围；本轮未重新测试全部兼容矩阵，未发布 GitHub。
