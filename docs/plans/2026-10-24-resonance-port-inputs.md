# 激光共振加工室六口进料 alpha.8 实施记录

Spec: 用户本轮批准的完整六口进料计划。执行方式：executing-plans，内联实施，末尾一次独立只读审查。

## 约束
六口共同配料，每口1000000；不绑定受光面；2/4/6束与三阶配方不变。控制器输出九格，流体输入六口共享1024000000mB。直接放入、单口菜单取放、组件与锁定、失效访问撤销。旧九格只取，旧批次按快照继续。保留旧产物、不安装、不发布，窗口前另问许可。

## 任务
- [x] 1. 六格缓冲、批次与旧九格迁移，RED/GREEN。
- [x] 2. 六口交互/能力、控制器输出边界、失效访问及自动化，RED/GREEN。
- [x] 3. 单口菜单、控制器只读预览、兼容取出页、同步和物品渲染。
- [x] 4. JEI/中英文指南/API/版本、测试和资源检查。
- [x] 5. 一次独立审查、修复回归、新旧栈、打包和窗口验收许可。

Pre-flight: 缓冲槽数由固定9改为实例6或9；批次快照必须同时支持6和9，旧批次引用LegacyInputs；控制器菜单仍保留既有公共入口，光口通过打开锚点限制为对应一格；能力每次操作核对所属控制器identity，拒绝缓存旧访问。
Ruling: 复用当前已隔离且含已批准未提交alpha.4-7的工作树，不提交整批历史脏文件；保存alpha.8前源码快照和所有旧产物SHA。避免把历史开发误提交或覆盖。
Ruling: 六格用局部DOWN/UP/FRONT/BACK/LEFT/RIGHT索引，朝向改变不交换库存；光路页仍沿用世界六向显示。用户面向设备的物料位置保持一致。

用户修订：新增共振室专用进料光口，ID overload_sim:laser_resonance_port；新模板六处使用新块，原共享光口兼容已有alpha.7结构。普通合成旧光口+漏斗产新光口1，保留原块与所有旧设备行为。
RED证据：initial-red.log 两个行为断言失败；ports-api-red.log 新接口尚不存在编译失败。

Task 1/2: 完成六口数据/迁移/访问核心。ports-first-green.log 587/587；legacy-ui-green.log 592/592，含旧九格固定批次与新六格跨重启切换、流体桶优先、旧共享光口。
Task 3: 单口菜单不可跨口，控制器预览与入流只读，旧库存切换只取出；六原料模型在内侧渲染，不增加方块或碰撞。
Ruling: 旧结构共享光口仍提供兼容进料，不自动移动方块；新搭建只使用专用光口。保持老存档继续运行，同时新玩法有独立注册块。

Task 4: current-full.log / legacy-full.log 各596项通过；JUnit148；7项资源检查通过，版本与发行完整性通过，源码JAR与311个当前Java源文件一致，25个已有产物SHA未变。API开头旧共享target措辞随正文更新为两个target，避免alpha.7描述残留。

Final review: 一次独立只读审查，无Critical；审查指出容量提示可能覆盖已有可配料配方的实际缺光原因。Ruling: 按用户要求的具体暂停原因将该项从Minor升为Important，在唯一修复轮中补失败回归；不保留误导性暂停提示。API旧target措辞已在Task4校稿修正，经当前文件确认。跨区块数据库崩溃原子性仍不在承诺范围；窗口必须实际验收或明确待验。

Final: fixed 容量诊断覆盖可配料配方缺光原因 — impossibleOtherRecipeNeverMasksPreparedRecipeOpticalPause 在review-red.log失败，修复仅在无其他可用原因时采用input_capacity；随后新旧全量GREEN待确认。

验证回归：legacy-final.log 中既有 configuredSideInputTurnsThroughCrystalAndConservesSplit 在异步延后断言处失败。查验LaserNetwork.tick在gameTime%20==0会再次付费，而并行测试修改/恢复共享世界时钟，原runAfterDelay(1)不能隔离该结算边界。Ruling: 仅将该测试的路径检查改为同步、临时移出20tick边界并finally恢复时钟，保留原全部路由/守恒/撤销断言；不改旧激光运行逻辑。风险是测试时钟隔离本身需两栈全量复验。

Final verification: JUnit148，新旧栈各597；7项资源/制造、版本、发行及源码JAR验证通过；历史25个产物SHA保持不变；审查修复及既有测试时钟隔离两栈GREEN。窗口验收待本轮电脑许可答复，未启动客户端。不安装/发布/打标签，保留工作树。

2026-10-25 窗口验收：用户“开始”重新授权电脑使用，独立克隆alpha28，备份options和验收前产物。实际发现批量槽自定义数量提示与原版item/Guide提示重叠（window-port-count-before-tooltip-fix.png）；抑制原版bulk槽tooltip，只保留自定义精确数量提示。同步修正旧fluid_hint文案。此修复仅客户端渲染与语言资源，待重启实际复验。

窗口补正：上/下口的2D物品原先只绕世界Y旋转，从轴向观察呈线状。材料渲染改为朝向各口法线、在自身平面内旋转；保持位置/浮动/碰撞/光束逻辑不变。下口旧图window-bottom-material-before-facing-fix.png作为修复前证据，重启后复验。

2026-10-25 Final window acceptance: passed. 854×480/scale2，六口手动进料、单格取放、共享1000mB跨口取回、拒绝异物、控制器只读/成品取出、JEI制造/说明/1+67+144+6/分层旋转均实测。六束真实100k入射后完成1批，扣8/16/4，下一批UP关闭停277/600，完整退出重启仍277/600和相同库存；恢复到69.1%后取消无新增扣料/产出，六路清零。数量提示重叠和上下口模型呈线状均实机RED→GREEN。仅两个客户端class和两套语言资源变化，公共/服务端字节与两栈597项通过时一致，JUnit148及构建再次通过。客户端已正常关闭，options含临时F8使用绑定已逐字节恢复；无延期验证。
