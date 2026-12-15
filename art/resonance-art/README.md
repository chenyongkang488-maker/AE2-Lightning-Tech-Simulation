# 闪电科技：模拟 · 绯紫共振

0.2.3-alpha.3 保留专用进料光口的原始方块模型，成型后只隐藏框架和玻璃。六面玻璃开孔与光口外沿对齐，所有模型贴图都能从项目根目录执行 `python scripts/generate-resonance-resources.py` 重建。只修改外观时执行 `python scripts/generate-resonance-art.py`。需要 Python 3 和 Pillow。

运行 `python scripts/preview-resonance-art.py` 可以离线预览模型。此脚本另需 NumPy 和中文字体，默认使用微软雅黑。可用环境变量 `RESONANCE_FONT` 指定字体文件。

![静态模型预览，非游戏截图](alpha3-preview.png)

![进料光口成型前后对照](alpha3-port.png)

- `resonance_chamber_formed.bbmodel` 包含连续框架、六个原样嵌入的进料光口、无缝玻璃、实体控制器和默认菱晶。每方块对应 16 个模型单位，外壳贴图密度为 32 像素每方块。灯带由客户端在成型时叠加。
- `../blockbench/laser_resonance_chamber_assembly.bbmodel` 保留 218 个实际施工位置。单件工程在同目录，文件名与方块 ID 一致。
- `crystal_idle.bbmodel` 为待机切面菱晶。三阶晶体源文件为 `../blockbench/resonance_crystal_t1.bbmodel` 至 `t3.bbmodel`，立体模型和物品栏像素图共用贴图，中央模型按 1.8 倍显示。
- 使用 `python scripts/verify-resonance-art.py` 和 `python scripts/verify-resonance-resources.py` 检查施工数量、通光孔、模型坐标、UV 和内嵌贴图。

## 历史版本存档

下列 0.2.2 记录及本目录下的 native、previews、window、window-fixture、旧版 JSON、preview-sheet.jpg 仅用于历史对照。新版窗口验收状态见对应版本的验证记录。

### 0.2.2 共振加工美术

制作日期：2026-10-25。基于已交付的 0.2.2-alpha.8 六口进料功能。

![Blockbench 实际预览](preview-sheet.jpg)

## 资源内容

- `resonance_chamber_formed.bbmodel`：完整成型外观，包含连续十二条粉白梁、八个角接头、六面观察窗与开孔套环，并带真实控制器和中央晶体参考。
- `native/`：在 Blockbench 5.2.2 / MCP 1.10.1 中真实打开、检查并通过 project codec 导出的六个可编辑工程。导出后的贴图字段重新嵌入原始PNG，避免Canvas重编码（尤其低透明度玻璃的预乘／反预乘）造成像素量化；导出几何保持不变。
- `previews/`：Blockbench 离屏视口的九张实际预览，包括整机正面、背面、底部、正视，独立光口、控制器和三阶晶体。
- `../blockbench/laser_resonance_chamber_assembly.bbmodel`：保留的施工清单工程；仍包含 218 个不同施工单元，展示实际如何搭建，与成型美术工程分开。
- `../blockbench/laser_resonance_port.bbmodel`、`laser_resonance_chamber.bbmodel`、`resonance_crystal_t1/t2/t3.bbmodel`：生成管线中的可编辑单件源文件。

原有施工量不变：控制器×1、框架×67、玻璃×144、专用光口×6。上下面和水平方向都有实际开孔。成型时统一呈现连续外壳；破坏或失效后恢复实际施工方块。控制器、原料物品、光轴和碰撞仍处于原位置。

## 编辑与再生成

权威美术生成器是 `scripts/generate-resonance-art.py`，它写入 `assets/overload_sim/resonance_art/` 中的几何数据、运行时模型、贴图和可编辑工程。整机立方体及玻璃顶点使用同一份数据，晶体为真实切面网格。`generate-resonance-resources.py` 完成原有数据生成后也调用此美术生成器。

在 Blockbench 中可直接打开 `native/` 的工程修改；若要保留修改经过下一次自动生成，应同步回生成器。直接编辑导出的工程不会自动修改 Java 渲染器。

整机以球心为局部原点、每方块 16 模型单位，总包络为 -56～56。前面朝向 -Z，控制器位于 X=-8～8、Y=-56～-40、Z=-56～-40。普通施工工程使用原模板坐标。二者是不同用途的工程，不要直接互换。

静态外壳：45 个立方体，24 个双面显示的观察窗面，共 588 个提交三角形。晶体每阶为一个可编辑网格、14 个不同顶点、18 个面（12 个三角面及6个四边面）；运行时每颗提交36个三角形，其中12个为三角面使用四边形通道产生的退化三角形。专用松散光口20个立方元素。未进行实际 FPS 基准测试。

陶瓷采用128×128像素图集，长梁按实际长宽比取样，接头与进料纹样有明确分区；玻璃32×32，alpha=32/255，高于游戏着色器0.1的裁切阈值。晶体图标32×32，I／II／III标记及独立配色保留；立体晶体有意对纯色区作调色板取样。

## 集成与验证

外壳仅替换已成型且全部相关区块已加载的共振室部件；独立框架、玻璃和其他设备沿用原样。兼容旧共享激光光口。客户端使用与服务端一致的合法空气判断，并保留世界视锥裁切，避免原先仅适用于特效的96格上限裁掉整座外壳。

已加入六面及90度旋转的实际顶点UV对照、孔洞和包络检查、洞穴空气／光源代理与旧光口别名回归。具体测试数量和结果见 `verification.json` 与包内 `evidence/`。

本次提供单独的 `lightning-tech-simulation-0.2.2-alpha.8-art-preview.jar`，内部版本仍是alpha.8，用于本轮美术预览；原alpha.8发行JAR及历史校验记录保持原样。ZIP是本轮美术与集成源文件包，完整目录清单见 `MANIFEST.sha256`，并非重新命名的正式alpha.9发布包。

窗口验收已通过，见 `window-acceptance.json` 及 `window/` 的18张实际游戏截图：854×480／GUI缩放2，四朝向、六面100k收光并加工、上下原料显示、拆口回显、旧共享光口与新口重建、洞穴空气、135格以外外壳、远离并返回区块、JEI图标与218方块施工清单及分层、保存回标题并重进同一世界均已检查。

![保存重进后的游戏内外观](window/37-world-reentry.png)

测试客户端已通过原生菜单正常关闭，原options.txt逐字节恢复，JEI临时搜索已清除，临时输入法切换已反向恢复。两次锁屏期间均停止窗口操作并等待用户解锁。未进行FPS或第三方着色器兼容性基准，也未把同进程重进世界说成第二次JVM启动。没有替换用户实例或远程发布。

`window-fixture/` 是独立测试数据包，仅可用于可丢弃测试世界。它包含先前alpha.8的发射器／测试配方及本轮四向场景命令，部分命令会清空指定区域。完整验收场景从已有alpha28测试世界复制，原存档不在交付ZIP内；全新世界需要先通过 `resonance_review:setup8` 放置控制器并自动搭建北向共振室，再运行 `resonance_review:sources8` 和 `resonance_art:setup`。`resonance_art:powers` / `stop` 控制测试来光。

## English

This artwork pass covers the complete resonance chamber, dedicated material input port and three cut resonance crystals. The formed machine uses continuous white/pink structural members and ungridded observation windows, with six actual open intake collars. Construction, recipes, inventories, interactions and optical rules remain unchanged.

The canonical geometry feeds both runtime rendering and editable projects. `native/` contains actual Blockbench project exports; `previews/` contains editor captures and `window/` contains18 accepted game captures. Native client acceptance passed, including six real inputs, four facings, break/reform, far rendering, chunk return, JEI and save-to-title/world reentry. The client exited normally and original settings were restored. The separate physical assembly project remains the218-cell building reference. Historical release files are preserved.
