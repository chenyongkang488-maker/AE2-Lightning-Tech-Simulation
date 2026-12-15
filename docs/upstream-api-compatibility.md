# 闪电科技前置与 API 兼容

闪电科技：模拟 0.2.3 面向 Minecraft 1.21.1、Java 21。默认使用 NeoForge 21.1.252，另测 21.1.268。详见 [11 组实测环境、客户端截图与已知问题](releases/0.2.3-verification.md)。

| 用途 | AE2 | AE2 Lightning Tech | Thunderbolt Core | GuideME | JEI（可选） |
| --- | --- | --- | --- | --- | --- |
| 默认运行 | 19.2.20 | 2.1.5 | 2.0.4 | 21.1.22 | 19.76.1.484 |
| 旧预览 | 19.2.18 | 2.1.2-beta4 | 2.0.3-beta3 | 21.1.19 | 19.64.0.455 |
| 先前 API | 19.2.18 | 2.1.2-beta2 | 2.0.3-beta2 | 21.1.19 | 19.44.0.403 |
| 主体编译基线 | 19.2.17 | 2.1.0 | 2.0.0 | 21.1.19 | 19.44.0.403 |

仅 beta4 测试组合加载 LDLib2 2.2.42。JEI 19.76.1.484 配套 MezzConfig 0.7.4。开发依赖由 [bootstrap](../scripts/bootstrap.ps1) 按[清单](../scripts/dependencies.json)下载并校验，不随模组分发。

## 设备中枢和绑定

AE2LT 2.1.5 将设备中枢的三个查询参数由 `Player` 扩展为 `LivingEntity`。主机、菜单与界面按完整方法签名匹配，每处只允许命中一个入口。仅对玩家查询补充线圈识别。支持装备目标的菜单通过 `isEntityEquipment()` 区分个人配置与其他穿戴者。服务端仍检查玩家、菜单、页签和原始物品身份。

新版前置还会校验交互距离。频率卡测试让模拟玩家站到目标旁，并在提供距离检查的版本验证远距离请求会被拒绝。游戏中的距离限制保持原样。

## 互斥接入

- 启动早期 Mixin 插件仅检查字节码，不提前加载目标类。CollectorCrystalApi、DeviceWorkbenchApi、LightningApi 全部存在时使用现代路径；缺少任一类时共同保留旧路径。损坏/不匹配的完整 API 桥初始化失败会明确报错，不静默回退到双重处理。
- 现代路径在 common setup enqueueWork 中注册三种模拟晶体和共振线圈。CollectorInventoryMixin、CollectorMixin、CoilWorkbenchMixin 不加载；不再替换上游工作台 ticker，其他附属注册的设备仍能运行。
- 现代 API 类仅位于 src/modernApi/java，单独以 beta4 编译并打入同一 JAR；主体继续按 2.1.0 编译。旧环境不链接现代实现或其 Mixin。源码 JAR 和完整源码包均包括现代目录。
- 工作台公共 API 只提供能量显示和 tick，没有完整 DeviceEnergyBuffer 操作。modern.CoilApiEnergyMixin 仅对本附属注册的 CoilDevice 返回原 CoilEnergy 缓冲，不更改其他设备的缓冲、适配器注册或 ticker。
- 中枢、状态构造适配、Minecraft/AE2 挖掘/扳手/滚轮以及其余既有 Mixin 保留，不能批量删除。

## 资源结算

集雷器只在正数实际入网后的 onCaptured 内执行一次绑定/培养，原生事件不再次培养。返回晶体由上游安装；上游成功观察事件只在最终安装结果匹配时发布本附属 Completed 事件。上游库存复制 ItemStack，因此以物品及组件/数量匹配最终结果，而非 Java 引用相等。回调换栈、取消和满仓不覆盖新栈、不多培养。

普通主机扣费使用 LightningApi.forHost，并保留 IActionSource；任意已解析网络使用 keyOf 转换。simulate 只是预检，不是预留。退款仍返回原事务的存储路径，记录实际接受量和剩余欠款；不能改成要求主机在线的普通 handler.insert。原有两种电压不互换，失败生成闪电、加工取消和重启恢复使用原结算规则。

## 构建与测试

可选的 `jeiCompat` 源码集按字节码签名启用。若 AE2LT 已提供现代布局入口 `ae2lt$fitMultiblockPreviewModern`，则由上游更新布局缓存。本附属独立处理小窗口高度和详情滚动。只有旧版 LDLib2 场景及渲染方法均匹配时，才应用相机和方块选取补丁。

在 PowerShell 中按需运行以下各组。需要分开保留日志时，给每次运行指定不同的 `-PgameTestDirectory`。

```powershell
.\scripts\bootstrap.ps1
.\gradlew.bat test runGameTestServer -PfluxTests -PmekTests -PcropTests -PjeiTests
.\gradlew.bat runGameTestServer '-PneoForgeVersion=21.1.268' -PfluxTests -PmekTests -PcropTests -PjeiTests
.\gradlew.bat runGameTestServer '-Pae2RuntimeVersion=19.2.18' '-PguideRuntimeVersion=21.1.19' '-Pae2ltRuntimeVersion=2.1.2-beta4' '-PthunderboltRuntimeVersion=2.0.3-beta3' -PjeiTests '-PjeiRuntimeVersion=19.64.0.455'
.\gradlew.bat runGameTestServer '-Pae2RuntimeVersion=19.2.18' '-PguideRuntimeVersion=21.1.19' '-Pae2ltRuntimeVersion=2.1.2-beta2' '-PthunderboltRuntimeVersion=2.0.3-beta2' -PjeiTests '-PjeiRuntimeVersion=19.44.0.403'
.\gradlew.bat runGameTestServer '-Pae2RuntimeVersion=19.2.17' '-PguideRuntimeVersion=21.1.19' '-Pae2ltRuntimeVersion=2.1.0' '-PthunderboltRuntimeVersion=2.0.0' -PjeiTests '-PjeiRuntimeVersion=19.44.0.403'
```

硫矿实测需同时传入 `-PmekTests -PsulfurTests`。将 `alltheores-3.2.0_neoforge_1.21.1.jar` 放入 `libs/`（SHA-256 `7de4018f8475874347bd8dc5b7551cad80c31446de8daae7c86aee5480f9c80a`）。AllTheOres 仅为此测试的硫矿提供方。

## English

The default 0.2.3 runtime uses [AE2LT 2.1.5](https://github.com/AE2-Lightning-Tech-Reborn/AE2-Lightning-Tech-Reborn/releases/tag/2.1.5) with [Thunderbolt 2.0.4](https://github.com/AE2-Lightning-Tech-Reborn/Thunderbolt-Core-Reborn/releases/tag/2.0.4). The hub supports both player and living-entity signatures and restricts coil settings to personal menus. JEI uses the upstream layout when available. LDLib2 is loaded only for the beta4 fixture. Main sources compile against AE2LT 2.1.0. The modernApi source set supplies the public extension implementations and the optional jeiCompat source set fits the upstream preview to the window. One collector/workbench path is active at a time. Modern hosts use LightningApi. Inactive-grid refunds retain their AE storage and durable debt handling. A narrowly scoped FE-buffer Mixin preserves coil operations missing from WorkbenchDevice.

Sources: [AE2LT beta4 release](https://github.com/AE2-Lightning-Tech-Reborn/AE2-Lightning-Tech-Reborn/releases/tag/2.1.2-beta4), [Thunderbolt beta3 release](https://github.com/AE2-Lightning-Tech-Reborn/Thunderbolt-Core-Reborn/releases/tag/2.0.3-beta3), [addon Issue #1](https://github.com/chenyongkang488-maker/AE2-Lightning-Tech-Simulation/issues/1).
