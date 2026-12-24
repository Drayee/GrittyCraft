# GrittyCraft 兼容与联动调研（NeoForge 1.21.1）

> 调研时间：2026-12-24。目标加载器：Minecraft 1.21.1 / NeoForge 21.1.268 / Java 21。
> 参考模组 jar 统一放在 `compat-mods/`（已忽略，不入库），用于拆包分析数据格式与 API。

## 1. 已下载的模组

| 模组 | 版本 / 文件 | 适配状态 | 前置 |
|---|---|---|---|
| Neo Tinkers'（匠魂 3 的 1.21.1 NeoForge 移植） | `NeoTinkers-1.21.1-3.12.1-v41.jar`（CurseForge id 1809650） | 1.21.1 NeoForge 可用，modid `tconstruct` | Neo Mantle `NeoMantle-1.21.1-1.21.0-v31.jar`（modid `mantle`） |
| TerraFirmaCraft | `TerraFirmaCraft-NeoForge-1.21.1-4.2.16.jar` | 1.21.1 NeoForge 可用，modid `tfc` | Patchouli `Patchouli-1.21.1-93-NEOFORGE.jar`（必需），JEI（可选） |
| Create | `create-1.21.1-6.0.10.jar` | 1.21.1 NeoForge 可用，modid `create` | Jar-in-Jar 自带 Flywheel 1.0.6、Ponder 1.0.82、Registrate 1.3.0 |
| Immersive Engineering | `ImmersiveEngineering-1.21.1-12.4.2-194.jar` | 1.21.1 NeoForge 可用，modid `immersiveengineering` | 无（JEI 可选） |
| Ex Deorum | `exdeorum-3.12.jar` | 1.21.1 NeoForge 可用，modid `exdeorum` | 无 |
| Tetra | `tetra-1.20.1-6.17.1.jar` | **仅 1.20.1（Forge 47 / NeoForge）**，1.21.1 暂无版本；需要 `mutil` | 仅作数据格式参考，不能在 1.21.1 运行 |

另下载的库模组（`compat-mods/libs/`）：

| 库 | 版本 | 用途建议 |
|---|---|---|
| Curios | 9.6.1+1.21.1 | 饰品/装备槽（工具腰带、刀鞘等） |
| GeckoLib | 4.9.6 | 工作台/机器/多方块动画模型 |
| Jade | 15.11.0 | 方块/实体信息提示（进度、能量、等级） |
| KubeJS | 2101.7.2 | 整合包作者脚本化配方（需要自定义 KubeJS 插件暴露工作台配方类型） |
| Cloth Config | 15.0.166 | 配置界面 |
| Moonlight Lib | 3.9.7 | 跨加载器工具库（动态数据、数据映射） |
| Placebo | 9.9.4 | 数据映射/配置工具库 |
| Patchouli | 1.21.1-93 | 游戏内手册（TFC 已依赖） |

> 下载源：本机直连 `cdn.modrinth.com`/`edge.forgecdn.net` 不稳，走 MCIM 镜像
> （`cdn.modrinth.com` → `mod.mcimirror.top`，`edge.forgecdn.net` → `mod.mcimirror.top`）。

## 2. 逐模组：数据格式、API 与联动点

### 2.1 Neo Tinkers'（modid `tconstruct`，依赖 `mantle`）

数据目录（`data/tconstruct/`）：
- `tinkering/materials/definition/<material>.json`：材料基础定义（`craftable` / `hidden` / `sortOrder` / `tier`）。
- `tinkering/modifiers/<modifier>.json`：**JSON 定义的材料特性/强化**。例：`reinforced.json` 用
  `modules` 数组描述效果（`tconstruct:reduce_tool_damage` + `formula` + `modifier_level` + `tool` 条件），
  并带 `level_display`。可看作「特性 = 一组可组合的 JSON 模块」。
- `tinkering/tool_definitions/<tool>.json`：工具定义模块（`material_stats`、`default_materials`、
  `multiply_stats`、`modifier_slots`、`statless_part_repair` 等），每个模块带参数与 `primary_part` 等。
- 配方：`recipe/smeltery/casts/...`、`recipe/tools/...` 等；另有 `tinkering/fluid_effects/*`。
- API（Java）：`slimeknights.tconstruct.library.modifiers.Modifier` / `ModifierHook` / `ModifierEntry` /
  `ModifierManager`，`slimeknights.tconstruct.library.materials.MaterialRegistry` / `IMaterialRegistry`，
  `library.tools.definition.module.*`（工具定义模块）。Mantle 提供 `slimeknights.mantle.data.loadable.*`
  （RecordLoadable/Field 数据加载框架），适合参考做我们自己的 JSON 数据加载器。

借鉴/联动：
1. **借鉴（推荐先做）**：给 GrittyCraft 加数据驱动的 `traits` / `modifiers`：
   - 材料特性 JSON（如「燧石脆」「铁坚韧」「木柄轻」）→ 描述一组效果模块（耐久倍率、速度、易碎、格挡等），
     参考 Tinkers 的 `modules`/`formula`/条件写法；工具 tooltip 显示特性名。
   - 现有 `ToolMaterials` + `Blades`/`Handles` 保留，特性挂在材质/工具上按等级触发。
2. **软联动**（仅当 `ModList.isLoaded("tconstruct")`）：数据包方式给 Tinkers 增加引用我们材料的材料/强化
   配方（`data/tconstruct/...`），或把我们的刃/柄注册成 Tinkers 材料来源；因移植版行为需实测，建议先做
   JEI/提示层面的兼容（配方显示、标签互认）。
3. 若做硬联动：需要 `compileOnly` 依赖 Neo Tinkers + Neo Mantle，且只做可选调用（不装不崩）。

### 2.2 TerraFirmaCraft（modid `tfc`）

数据目录 `data/tfc/recipe/`（按配方类型分子目录）：
`knapping`、`anvil`、`alloy`、`barrel`、`blast_furnace`、`bloomery`、`casting`、`chisel`、`collapse`、
`crafting`、`glassworking`、`heating`、`landslide`、`loom`、`pot`、`quern`、`scraping`、`sewing`、`welding`。

- **敲击（knapping）** JSON：`{"type":"tfc:knapping","knapping_type":"tfc:goat_horn","pattern":["#####",...5x5],"result":{...}}`
- **铁砧（anvil）** JSON：`{"type":"tfc:anvil","ingredient":{"tag":"c:double_sheets/wrought_iron"},"rules":["hit_not_last","bend_last"],"tier":3,"result":{...}}`
- 相关类：`net.dries007.tfc.common.recipes.KnappingRecipe` / `AnvilRecipe`，容器
  `KnappingContainer` / `AnvilContainer` / `AnvilPlanContainer`，JEI 分类与转移
  `compat.jei.category.KnappingRecipeCategory`、`compat.jei.transfer.AnvilRecipeTransferHandler`。

借鉴/联动：
1. **敲击网格**与我们「燧石打磨」天然契合：5×5 `pattern`（`#`/空格）+ `knapping_type` 的机制可以
   变成我们打磨/敲击台的数据格式或直接参考其网格 UI 交互。
2. **数据包软联动**：新增 `data/tfc/recipe/knapping/*.json` 产出我们的燧石刃（`grittycraft:axe_blade` 等），
   玩家用 TFC 敲击即可获得；金属件（板/双板）可参考其 `c:double_sheets/<metal>` 标签体系。
3. **原始冶炼流程**（陶窑、炭窑、高炉、坩埚/陶罐）：可直接参考其配方类型与多块结构，后续替代原版熔炉。
4. TFC 与我们的「移除原版工作方块」有重叠：TFC 自带大量原版替代设备，需要在兼容层里避免重复移除/冲突
   （例如 TFC 自己的 crafting 配方、工具台）。

### 2.3 Create（modid `create`）

数据目录 `data/create/recipe/`：`mixing`、`compacting`、`blasting`、`campfire_cooking`、
`sequenced_assembly`、`stonecutting` 等；`sequenced_assembly` 是序列组装：

```json
{"type":"create:sequenced_assembly","ingredient":{"tag":"c:plates/gold"},"loops":5,
 "sequence":[{"type":"create:deploying","ingredients":[...]}, ...],
 "results":[{"id":"create:precision_mechanism","chance":120.0}, ...]}
```

- 相关类：`com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe` /
  `SequencedAssemblyRecipeBuilder` / `Serializer`，机械臂
  `com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType` / `ArmInteractionPoint`，
  数据注册 API `com.simibubi.create.api.registry.CreateDataMaps` 等；Create 6 自带 Flywheel/Ponder/Registrate JiJ。

借鉴/联动：
1. **序列组装配方类型**：给工作台加「有序步骤 + 概率产物」的配方（刃 → 装配 → 柄 → 绑带），
   可完全照搬其 JSON 结构（step 列表、loops、chance 结果）。
2. **自动化联动**：我们已有 `Capabilities.ItemHandler.BLOCK`（合金工作台、多方块控制器、接口），
   漏斗/溜槽可自动进出；如需 Create 机械臂直接操作工作台，可注册一个 `ArmInteractionPointType`
   （`compileOnly` Create，运行时软检测）。
3. 数据包联动：给 Create 加 `sequenced_assembly` / `mixing` / `pressing` 配方引用我们的合金材料。

### 2.4 Immersive Engineering（modid `immersiveengineering`）

- 多方块 API：`blusunrize.immersiveengineering.api.multiblocks.blocks.MultiblockRegistration` /
  `MultiblockRegistrationBuilder`、`logic.IMultiblockLogic` / `IMultiblockState` / `IMultiblockBE`、
  `env.IMultiblockContext` / `IMultiblockLevel`、`component.*`（`IServerTickableComponent`、
  `IClientTickableComponent`、`RedstoneControl`、`ComparatorManager`）、`util.MultiblockFace` 等。
- 数据目录：`data/immersiveengineering/recipe/`（`alloysmelter`、`arcfurnace` 等，见样例
  `data/immersiveengineering/recipe/alloysmelter/brass.json`）、`structure/`、`worldgen/`、`loot_table/` 等；
  蓝图/多方块模板与蓝图渲染类 `BlueprintRenderer`、`ManualElementMultiblock`。

借鉴/联动：
1. 我们的 `MultiblockPattern` / `MultiblockValidator` / `MultiblockRenderer` 可参考其组件化设计
   （每个多方块 = logic + 若干 component + 环境，自带比较器/红石/状态同步），并借鉴蓝图结构文件思路。
2. **数据包联动**：IE 的合金炉/电弧炉配方用标签输入，只要我们的金属提供
   `c:ingots/*`、`c:plates/*` 等通用标签（我们现在只有 `grittycraft:*` 标签），就能自动互通；
   同时可以给 IE 写配方产出我们的部件（如我们的板/粉）。
3. 焦炉/高炉/轧机等设备与本模组「金属加工路线」方向一致，可作为后续阶段的设计参考。

### 2.5 Ex Deorum（modid `exdeorum`）

- **筛子配方** JSON（`data/exdeorum/recipe/sieve/<block>/<mesh>/<result>.json`）：

```json
{"type":"exdeorum:sieve","ingredient":{"item":"minecraft:soul_sand"},
 "mesh":{"item":"exdeorum:flint_mesh"},
 "result":{"id":"minecraft:bone","count":1},
 "result_amount":{"type":"minecraft:binomial","n":1.0,"p":0.1}}
```

- 其他配方目录：`barrel_compost`、`barrel_mixing`、`barrel_fluid_mixing`、`barrel_fluid_transformation`、
  `compressed_sieve`、`crook`、`hammer`、`crucible`、`hammer` 等；
- 相关类：`thedarkcolour.exdeorum.recipe.sieve.SieveRecipe` / `CompressedSieveRecipe`、
  `recipe.SingleIngredientRecipe`、`recipe.RecipeCaches`、`recipe.crook.CrookRecipe`、
  `recipe.hammer.HammerRecipe`、JEI 分类 `compat.jei.category.SieveCategory` 等。

借鉴/联动：
1. **筛子**（roadmap 阶段 2）：直接采用类似 JSON 结构（input + mesh + result + `result_amount` 概率/
   二项分布），比 TFC 的 5×5 敲击简化，适合我们的「筛矿」。
2. **数据包联动**：给 Ex Deorum 写 `data/exdeorum/recipe/sieve/...` 配方产出我们的燧石/矿屑；
   或当 `exdeorum` 已安装时，我们的筛子直接读取其筛子配方（软依赖），避免重复平衡。
3. 若 roadmap 里「星辉生万物」就是 Ex Deorum（中文名），那筛矿直接对接其 `exdeorum:sieve` 格式即可。

### 2.6 Tetra（仅 1.20.1，参考数据格式）

`data/tetra/` 目录：`materials`、`modules`、`schematics`、`improvements`、`actions`、`effects`、
`crafting_effects`、`item_effects`、`modifier_effects`、`synergies`、`repairs`、`replacements`、`tiers`、
`tweaks`、`worldgen` 等。
- 材料 JSON（`data/tetra/materials/bone/bone.json`）：`key`、`category`、`primary/secondary/tertiary`、
  `durability`、`integrityCost/integrityGain`、`magicCapacity`、`toolLevel`（`minecraft:stone` 等）、
  `toolEfficiency`、`tints`、`textures`、`material.items` 等。
- 模块 JSON（`data/tetra/modules/...`）：`slots`、`type`、`tweaks`、`variants`（耐久/完整度/模型/材质）。
- `schematics` 数据驱动工作台交互与槽位布局。

借鉴：
- 1.21.1 无可用版本，**不要硬依赖**；仅借鉴「材料 stats + 模块 slots + variants」的数据结构，
  和我们的 `ToolPartsComponent`（头/柄/绑带）很接近，可以给 GrittyCraft 加 `schematics` 风格的
  「刃/柄/绑带槽位布局」配置数据，让工作台界面与配方完全数据驱动。

## 3. 可用的库（lib）与推荐用法

| 场景 | 库 | 说明 |
|---|---|---|
| 工具/饰品槽位 | Curios 9.6.1 | 腰带/刀鞘/工具袋等；注册 Curios 物品可让玩家装备我们的工具袋 |
| 动画模型 | GeckoLib 4.9.6 | 工作台动作、多方块动态；数据驱动动画 |
| 游戏内手册 | Patchouli 1.21.1-93 | 配方/流程说明；TFC 已依赖，兼容两边可共用 |
| 方块信息提示 | Jade 15.11.0 | 显示我们方块实体的进度/能量/工具槽/等级；比自绘 tooltip 省事 |
| 整合包配方脚本 | KubeJS 2101.7.2 | 让整合包改我们的工作台配方（需提供 KubeJS 插件 schema）；也可由 KubeJS 读我们的数据 |
| 配置界面 | Cloth Config 15.0.166 | 配置项更友好（可选） |
| 数据/兼容工具 | Moonlight Lib 3.9.7、Placebo 9.9.4 | 数据映射、跨模组软兼容辅助（可选，非必须） |
| 数据加载框架 | Neo Mantle（Neo Tinkers 依赖） | `slimeknights.mantle.data.loadable.*` 的 RecordLoadable 模式可参考用于我们的 traits JSON |

直接内嵌的小工具：我们的 `JeiPlugin`（JEI 19.76.1.484）已经是必需兼容；JEI 还提供 `IRecipeTransferHandler`
等现成 API，继续沿用。

## 4. 建议联动路线

**阶段 A：数据层互通（低风险、优先）**
1. 给 GrittyCraft 的金属/材料补通用标签 `c:ingots/*`、`c:plates/*`、`c:nuggets/*`、`c:dusts/*` 等，
   让 Create、IE、TFC、Neo Tinkers 的配方能自动使用我们的材料。
2. 兼容数据包：`data/tfc/recipe/knapping/`（用 TFC 敲击做我们的燧石刃）、
   `data/exdeorum/recipe/sieve/`（筛出我们的燧石/矿屑）、
   `data/create/recipe/*` / `data/immersiveengineering/recipe/*`（我们的合金→机器配方）。
3. 保持配方过滤只删 `minecraft:*`：已验证 `Removed 1290 vanilla recipes, 12 recipes remain`，模组配方不受影响。

**阶段 B：运行期软兼容（`ModList.isLoaded` 检测 + `compileOnly` 可选依赖）**
- Neo Tinkers：注册我们的材料/特性数据到 Tinkers（或只让 Tinkers 识别我们的部件物品），
  以及兼容 TFC 的敲击/铁砧配方产出我们部件。
- Create：注册 `ArmInteractionPointType` 让机械臂可操作工作台；
  可考虑新增 `grittycraft:sequenced` 序列组装配方类型（照 Create 的 JSON 结构）。
- Ex Deorum：筛子配方直接读取/复用 `exdeorum:sieve` 格式。
- 注意 TFC 与我们的「移除原版工作方块」重叠（TFC 有自己的 crafting/设备），需在其加载时对
  `RemovedWorkstations` 做例外表。

**阶段 C：玩法与设计借鉴（纯参考，不依赖）**
- 匠魂：数据驱动 `traits` / `modifiers`（燧石脆、铁坚韧、木柄轻）。
- TFC：5×5 敲击界面、陶窑/炭窑/高炉/铁砧原始冶炼。
- IE：多方块 logic + component + 蓝图预览的结构。
- Tetra：`schematics` 槽位布局与材料 stats 的 JSON 组织。
- Create：序列组装 / 机械臂交互点。

## 5. 现状限制
- Tetra 1.21.1 无版本，本调研仅参考其 1.20.1 数据格式。
- Neo Tinkers / TFC 尚未与 GrittyCraft 做联调测试；建议下一步把 `compat-mods` 里的 jar
  （Neo Tinkers + Neo Mantle、TFC + Patchouli、Create、IE、Ex Deorum）一起拷入 `run/mods` 做联合启动测试，
  观察配方过滤、原版工作方块移除、背包 1×1 与这些模组 UI 的冲突。

## 6. 已实现：弱依赖框架 + 筛子试点（Ex Deorum）

已落地的「有对方模组就用对方 API，没有就用内部移植实现」框架与第一个试点：

- **框架**
  - `compat/CompatHooks`：`ModList.get().isLoaded(modId)` 统一门禁。
  - `neoforge.mods.toml`：`exdeorum` 声明为 `type="optional"`（未安装不影响启动）。
  - `build.gradle`：`compileOnly files('libs/compat/exdeorum-3.12.jar')`（jar 在 gitignore 的 `libs/` 下，需保留）。
- **内部实现（回退）**
  - 新配方类型 `grittycraft:sieve`（`recipe/SieveRecipe`），JSON 结构与 `exdeorum:sieve` 对齐：
    `ingredient` / `result` / `result_amount`（原版 `NumberProvider`：constant / uniform / binomial）/
    可选 `mesh`（`Ingredient`）/ `by_hand_only`。
  - `processing/sieve/SieveDrop` + `SieveLoot`：合并内部配方与可选模组掉落源；
    `rollDrops(ServerLevel, drops)` 用 `LootContext` 对每个掉落做数量随机。
  - `processing/SieveBlock` 交互：手持筛网物品（`grass_mesh` / `silk_mesh` / `copper_mesh` /
    `iron_mesh` / `alloy_mesh`）右键安装/更换筛网；手持食材（沙砾、泥土等）右键筛；
    未装筛网时提示 `message.grittycraft.sieve.no_mesh`；没有匹配配方返回 PASS，不误伤其它交互。
  - 内置配方：`data/grittycraft/recipe/sieve/` 3 个（沙砾→燧石 12%、沙砾+铁筛网→赤铁矿碎块 5%、
    泥土→草纤维 15%）。
- **Ex Deorum 直接 API 适配**
  - `compat/ExDeorumSieveCompat`（仅 `exdeorum` 存在时被加载）：通过 `ERecipeTypes.SIEVE` +
    `level.getRecipeManager().getAllRecipesFor` 读取 `SieveRecipe.ingredient()` / `result()` /
    `resultAmount()`（`NumberProvider`，含其 `exdeorum:summation` 等自定义 provider）。
  - 数据包条件配方：`data/exdeorum/recipe/sieve/...` 带
    `"neoforge:conditions": [{"type":"neoforge:mod_loaded","modid":"exdeorum"}]`，装 Ex Deorum 时
    给它的筛子加我们的产出（沙砾→赤铁矿碎块、泥土→草纤维），未安装时安全跳过。
- **验证结果（2026-12-24，runServer）**
  - 无 Ex Deorum：`Loaded 1305 recipes`（1290 原版 + 12 旧模组配方 + 3 筛子配方），无解析错误。
  - 有 Ex Deorum：`Loaded 2682 recipes`（含 `exdeorum:sieve` 541 条与 2 条 grittycraft 条件配方）；
    探针显示 `internalSieveRecipes=3 exDeorumSieveRecipes=541 exDeorumGrittyRecipes=2 extGravelDrops=70`，
    `rollDrops` 执行无异常。
