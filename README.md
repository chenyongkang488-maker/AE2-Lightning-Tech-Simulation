# 闪电科技：模拟

[English](README.en.md) · [更新记录](CHANGELOG.md) · [许可范围](LICENSES.md)

作者：**qiqi**。为 **Minecraft 1.21.1 / NeoForge** 制作的 AE2 Lightning Tech 附属模组，用雷击培养可重复使用的模拟水晶，通过 ME 网络生产矿物、作物、木材和生物战利品。

[**正式版 0.2.3**](docs/release/0.2.3.md) 新增[激光共振加工室](src/main/resources/assets/overload_sim/ae2guide/_zh_cn/laser-resonance.md)。六个面中心各放一个共振进料光口，原料可从任意口放入。用 2、4 或 6 束相向激光加工三阶晶体，从控制器取出成品。升级前请备份存档，正式版 0.2.2 无法识别共振室和共振晶体。

线圈挖掘不再产生粉色轨迹。可在[客户端显示设置](docs/MACHINE_CONFIGURATION.md)中关闭环状矩阵的一体化外观和爆发电弧，保留原方块和激光。

外部激光采用常亮光芯和轻微流动的外层，内部粉色细光束保持静止。续报延迟时，客户端最多多显示 10 tick，收到停机或改道信息就立即更新。

使用通用外壳的早期测试版共振室请保留控制器，手动换为 67 个共振框架、144 块共振通光玻璃和 6 个共振进料光口。专用件不能与普通件混用。

保留四档过载水晶母岩、氟石和硫模拟、原初模块、六面偏折矩阵及 JEI 结构预览。网络 FE 供电使用可选 Applied Flux 的 FE 存储单元。通过 **主菜单 → 模组 → 闪电科技：模拟 → 配置** 调整机器数值、容量上限和爆炸开关，操作说明见 [机器配置](docs/MACHINE_CONFIGURATION.md)。

![成型高能激光发射器](art/previews/laser-emitter-reactor.png)

![完美模拟水晶与普通水晶](art/crystal_preview.png)

## 安装

需要 **Java 21**，客户端与服务器安装同一版本。将本模组的普通 JAR 放入游戏实例的 `mods/`，并安装下表前置。升级时先备份存档、移走旧版附属模组，避免重复加载；`sources.jar` 和源码 ZIP 用于开发，不放入 `mods/`。

| 必需组件 | 支持版本 |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | ≥21.1.252、<21.2，已测 21.1.252 和 21.1.268 |
| Applied Energistics 2 | ≥19.2.17、<20，已测 19.2.17、19.2.18 和 19.2.20 |
| AE2 Lightning Tech | ≥2.1.0、<3，推荐 2.1.5，保留 Reborn 2.1.0 支持 |
| Thunderbolt Core | ≥2.0.0、<3，推荐 2.0.4 |
| GuideME | ≥21.1.19、<21.2，已测 21.1.19 和 21.1.22 |

表中范围来自本附属的版本声明。使用 AE2LT 2.1.5 时，请同时满足上游要求，选用 AE2 ≥19.2.17 且 <19.3、Thunderbolt ≥2.0.3 且 <3。Reborn 与新主项目使用相同模组 ID，只装一套。

升级到 [AE2 Lightning Tech 2.1.5](https://github.com/AE2-Lightning-Tech-Reborn/AE2-Lightning-Tech-Reborn/releases/tag/2.1.5) 时，若旧存档含有需要保留的猪咪方块或物品，请先备份，并在首次打开存档前装好兼容的 Pigmee Craft。

AE2LT 2.1.5 无需 LDLib2。旧版 2.1.2-beta4 组合使用 LDLib2 2.2.42。JEI 可选，本次测试将 JEI 19.76.1.484 与 MezzConfig 0.7.4 配套使用。Mekanism 可选，已验证 10.7.19.85。硫矿绑定需要提供硫矿标签的模组，例如 AllTheOres。详见[实测组合、已知问题和截图](docs/releases/0.2.3-verification.md)及[复测方法](docs/upstream-api-compatibility.md)。

本项目不分发 Minecraft 本体或前置模组。固定的开发依赖下载地址及 SHA-256 见 [依赖清单](scripts/dependencies.json)。

## 主要玩法

- **过载输出接口**：36 个虚拟资源槽，两页配置；普通模式供给邻接容器，无线模式按源槽供给指定目标面。安装感应卡后向去重后的所有连接供 FE。连接工具右键源接口 → Shift＋滚轮选槽 → 右键目标面；目标管理页可删除连接。没有回收或被动输入。开发接口及范围配置见 [过载输出接口 API](docs/output-interface-api.md)。

- **模拟水晶**：空白 → 记录模拟对象 → 额外培养 10 次雷击 → 完美水晶。接受自然、人工和指令雷击；数据包可以限制雷击类型。完美水晶作为模板反复使用。
- **材料绑定**：在闪电收集器所在高度的水平 5×5 区域摆放同种材料，中心除外，共 24 格。矿物使用粗矿块，钻石等使用储存块；作物种在相同高度的耕地上方，树苗种在泥土类方块上方。收集器受雷后消耗材料或植株，保留土壤。
- **生物绑定**：副手持空白水晶被雷击时，有 **33%** 概率记录半径 5 格内最近的适用生物；创造模式可用，通常支持具有刷怪蛋的模组生物。凋零、末影龙和坚守者使用专门掉落规则。
- **过载模拟室**：单方块机器，通过闪电坍缩矩阵扩展至 128 并行，支持四张加速卡、自动弹出、过载频率及从 ME 网络中的应用通量 FE 存储单元充电。AE 能源单元只承担网络运行开销；也可使用外部 FE 供电。每次操作消耗高压闪电。
- **多方块模拟室**：外尺寸 3×3×3～7×7×7，分别容纳 9 / 16 / 25 / 36 / 49 个完美水晶。框架构成边框与顶面，四面聚能石英玻璃，底部放框架或模块；控制器和可选过载 ME 接口位于底部非角边框。
- 多方块基础周期 **180 tick**，每个参加生产的水晶消耗 **1000 FE + 1 高压闪电**。效率模块最多减少 104 tick，时运最多 ×1024；过载模块额外消耗 1 极高压并将周期减半；熔炼模块额外消耗 2 高压，粗矿或远古残骸转为双倍熔炼结果。费用在完成时结算，随时取放水晶会取消当前批次且不收费。
- 多方块拥有 **128 个输出缓冲格，每格最多 1024 件**，分页显示；提取时恢复正常物品堆叠。成型结构的过载接口可将产物送入 AE，不能接收的保留在缓冲。
- **过载雷鸣线圈**：在过载装备工作站安装过载核心、模块并绑定网络。短按右键松开劈目标，蓄力 1.5 秒松开劈自己；默认 10 高压产生人工雷，极高压模块启用后 10 极高压产生自然雷。
- 线圈支持拟态挖掘、终极破坏、效率 X、时运 V、精准采集、T1/T2/T3 能量模块及扳手模块。扳手模式支持 AE2 和可选 Mekanism 配置器，**Shift＋滚轮**切换用途。
- **激光与粒子系统**：高能激光发射器、五种矩阵、坍缩核心和球形粒子约束器；包含光路、FE/闪电结算、粒子储存和可选应用通量兼容。
- **强能工作站**：7×7×7，使用通用激光框架、玻璃和光口。单束激光超过 1G FE 时继承过载处理工厂配方，仅消耗材料，每两 tick 最多 1024 并行；九格输入、九格输出各可存一百万件，支持流体槽与容器交互。
- **JEI结构浏览（可选）**：包括激光共振加工室在内的九种多方块可通过控制器查看三维搭建结构、完整材料数量和单层视图；支持旋转、缩放及环矩阵平躺切换，见[操作说明](docs/jei-multiblock-preview.md)。
- **自动搭建**：激光/粒子设备和原多方块模拟室控制器均可从背包优先取材，再从已连接的 AE 网络补齐；约束器使用带正面控制器的双层底座。

物品上长按 **G** 打开指南；手持线圈按 G 进入闪电科技设备配置。完整材料与制造费用见 [18 项制造配方](docs/manufacturing-recipes.md)。

![成型多方块模拟室](art/verification/alpha10-orange-overload-orb.png)

## 给整合包和附属模组作者

支持数据包配方、公共标签、输出提供器和可取消 Java 事件；不直接依赖 KubeJS。具体接口和示例：

- [数据包与 Java API](docs/api.md)
- [矿物、生物与通用适配](docs/compatibility-api.md)
- [耕地作物与神秘农业适配](docs/crop-compatibility-api.md)
- [多方块结构、升级和结算](docs/multiblock-api.md)
- [激光与粒子配置/API](docs/laser-particle-api.md)

显式配方优先于自动识别。通用适配不会复制生物装备/个体 NBT、来源耕地等级、crux 或植株方块实体；特殊内容可以用上述 API 覆盖。AE2 支持模板和物流，目前尚未实现原生 AE2 CPU 按需自动合成接口。

## 从源码构建

使用 Java **21 JDK**；发布检查脚本需要 Python **3.11 或以上**。Gradle 8.8 由仓库内 Wrapper 下载并校验。脚本不要求特定盘符。开发依赖放在忽略的 `libs/`，不会捆绑进发布 JAR。

JEI 的两个编译基线为 19.44.0.403 和 19.64.0.455，开发运行默认使用 19.76.1.484。开发环境可用 `-PjeiTests` 显式加载运行集成。

Windows PowerShell：

```powershell
.\scripts\bootstrap.ps1
.\gradlew.bat verifyReleaseVersion build runGameTestServer --no-daemon
python .\scripts\verify-release.py
```

Linux / macOS（需要 PowerShell 7 的 `pwsh` 来下载开发依赖）：

```bash
pwsh -File scripts/bootstrap.ps1
chmod +x gradlew
./gradlew verifyReleaseVersion build runGameTestServer --no-daemon
python3 scripts/verify-release.py
```

也可以执行 `scripts/build.ps1 -GameTests`，或使用 `-Client` 启动开发客户端。产物位于 `build/libs/`；版本唯一来源为 `gradle.properties` 的 `mod_version`。贡献和可选兼容测试见 [CONTRIBUTING.md](CONTRIBUTING.md)。

## 美术与许可

Blockbench 分层工程保存在 [art/](art/)，完美模拟水晶用作模组标志。原创代码、文档和原创美术使用 **MIT**；改编的过载输出接口代码与界面布局使用 **LGPL-3.0-only**；改编水晶（含超限水晶）、标志、七个模块图标及输出接口贴图保留 **CC BY-NC-SA 3.0**。出处、修改说明及范围见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 和 [LICENSES.md](LICENSES.md)。这是独立附属项目，前置模组不随发布包分发。

## 反馈与测试范围

报告问题时提供游戏/加载器/前置版本、复现步骤和 `latest.log` 或崩溃报告；仓库提供中英双语反馈模板。历史验收见 [验证记录](docs/verification.md)。长期存档、多人环境及更多第三方模组仍需要进一步联调。
