# GrittyCraft 模块化部件工具系统（v1）设计文档

> 日期：2026-12-23  
> 状态：待评审  
> 基线：Minecraft 1.21.1 / Forge 52.1.22 / Java 21

## 1. 背景与目标

GrittyCraft 当前（阶段 1）使用单个固定物品（`flint_axe`、`flint_shovel`、`flint_spear`、`flint_dagger`）表示工具，且直接绑定单一 `GrittyTiers.FLINT`。随着后续加入木、石、骨、金属等多种材质与不同工具柄/连结材料，固定物品会产生组合爆炸。

因 Tinkers' Construct（匠魂）目前在 Minecraft 1.21.1 上无官方 Forge 版（官方主线停留在 1.20.1，1.21.1 方向转向 NeoForge 且未正式发布），本设计采用 **自建轻量化部件工具系统**，保留 Forge 1.21.1 技术基线，并天然复用现有的定时工作台与附加材料流程。

### 目标
1. 工具由 **头（Head）+ 柄（Handle）+ 连结（Binding）** 三个部件组成，三者均参与属性计算。
2. 直接复用现有阶段 1 部件物品（`*_blade` 作为头、`branch` 作为柄、`grass_rope` 作为连结）。
3. 复用现有 `DirtWorkbenchBlockEntity` 与 `grittycraft:workbench` 定时合成流程完成组装，不引入新的组装工作站。
4. 使用 Minecraft 1.21.1 原生 Data Component（`grittycraft:tool_parts`）持久化与同步部件数据。
5. 使用原版 3 层贴图 + 动态染色渲染，新增材质无需绘制整套工具贴图。
6. 所有新逻辑内聚在独立玩法子包 `com.grittycraft.tool` 中，与现有阶段 1 代码仅通过最小接口连接；阶段 1 代码暂不整体搬家。

### 非目标（v1 不做）
- 不新增独立“工具组装台”方块或拆解/换件 UI。
- 不实现数据包 JSON 加载的材质体系（首版用 Java 注册表，保留后续迁移边界）。
- 不实现词条/技能/经验升级系统（留给后续版本）。
- 不实现匠魂联动兼容层。
- 不新增镐（Pickaxe）或其他工具类型，首版聚焦现有的 `axe` / `shovel` / `spear` / `dagger`。

---

## 2. 包结构与边界

保持主包 `com.grittycraft` 作为启动入口与公共注册装配点，新增玩法子包 `com.grittycraft.tool`：

```text
com.grittycraft.tool/
├── ToolPartType.java           # 部件槽位枚举：HEAD, HANDLE, BINDING
├── ToolType.java               # 工具类型枚举：AXE, SHOVEL, SPEAR, DAGGER（基础伤害/攻速/默认物品名）
├── ToolMaterial.java           # 材质定义记录（不可变 record）
├── ToolMaterials.java          # 材质注册表（flint / branch / grass_rope 及查找/默认回退）
├── ToolPartItems.java          # 物品 -> (ToolPartType, materialId) 映射与组装解析
├── ToolPartsComponent.java     # Data Component 数据结构（head, handle, binding）+ Codec / StreamCodec
├── ModularToolStats.java       # 纯函数属性计算器
├── ModularToolData.java        # DataComponentType DeferredRegister（grittycraft:tool_parts）
├── ModularToolItem.java        # 通用模块化工具基类接口/共享逻辑（属性、Tooltip、名称、修理、耐久）
├── ModularAxeItem.java         # 继承 AxeItem，委托共享逻辑
├── ModularShovelItem.java      # 继承 ShovelItem，委托共享逻辑
├── ModularSwordItem.java       # 继承 SwordItem，用于 spear / dagger，委托共享逻辑
└── ToolClientColors.java       # 客户端 3 层染色处理器注册逻辑
```

### 对外最小接线点（修改现有文件）
1. `GrittyCraft.java`：向 `modEventBus` 注册 `ModularToolData.DATA_COMPONENTS`。
2. `GrittyItems.java`：注册 4 个通用模块化工具物品 `modular_axe`、`modular_shovel`、`modular_spear`、`modular_dagger`。
3. `GrittyCreativeTabs.java`：创造栏展示带默认部件组件（`flint / branch / grass_rope`）的 4 把 `modular_*` 工具，隐藏旧 `flint_*` 工具。
4. `GrittyClientEvents.java`：监听 `RegisterColorHandlersEvent.Item` 并调用 `ToolClientColors.register(...)`。
5. `DirtWorkbenchBlockEntity.java`：在 `tryStart` 扣减材料之前，基于 `activeInputs` 快照调用 `ToolPartItems.applyPartsFromInputs(result, this.activeInputs)`（仅当 `result.getItem()` 为模块化工具时写入 `tool_parts` 组件）。

现有 `GrittyItems` 中的 `flint_axe`、`flint_shovel`、`flint_spear`、`flint_dagger` 保留注册，避免旧存档物品 ID 丢失，但不再作为配方产出。

---

## 3. 核心数据与公式

### 3.1 `ToolPartsComponent`
Data Component ID：`grittycraft:tool_parts`

```java
public record ToolPartsComponent(ResourceLocation head, ResourceLocation handle, ResourceLocation binding)
```
- `CODEC`：`RecordCodecBuilder.create(...)`，序列化 3 个 `ResourceLocation`。
- `STREAM_CODEC`：`StreamCodec.composite(...)`，网络同步 3 个 `ResourceLocation`。
- 默认回退常量 `DEFAULT`：`new ToolPartsComponent(ToolMaterials.FLINT_ID, ToolMaterials.BRANCH_ID, ToolMaterials.GRASS_ROPE_ID)`。

### 3.2 `ToolMaterials`（v1 内置材质）

| 材质 ID | 允许部件 | 主色（ARGB） | 基础耐久 | 耐久倍率 | 耐久加成 | 挖矿速度 | 速度倍率 | 攻击伤害 | 攻速修正 | 挖掘等级标签 | 修理材料 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `grittycraft:flint` | `HEAD` | `0xFF5A5F66` | 160 | 1.0 | 0 | 4.5 | 1.0 | 1.5 | 0.0 | `BlockTags.INCORRECT_FOR_STONE_TOOL` | `Items.FLINT` |
| `grittycraft:branch` | `HANDLE` | `0xFF8A6239` | 0 | 1.0 | 0 | 0.0 | 1.0 | 0.0 | 0.0 | — | `GrittyItems.BRANCH` |
| `grittycraft:grass_rope` | `BINDING` | `0xFF8B9B4E` | 0 | 1.05 | 12 | 0.0 | 1.0 | 0.0 | 0.0 | — | `GrittyItems.GRASS_ROPE` |

查找语义：若 `ResourceLocation` 未在注册表中找到或部件类型不匹配，回退至该部件槽位的默认材质，避免存档版本变化或异常数据导致崩溃。

### 3.3 `ToolPartItems` 物品映射（v1）
- `HEAD`：
  - `GrittyItems.AXE_BLADE` → `grittycraft:flint`
  - `GrittyItems.SHOVEL_BLADE` → `grittycraft:flint`
  - `GrittyItems.SPEAR_BLADE` → `grittycraft:flint`
  - `GrittyItems.DAGGER_BLADE` → `grittycraft:flint`
- `HANDLE`：
  - `GrittyItems.BRANCH` → `grittycraft:branch`
- `BINDING`：
  - `GrittyItems.GRASS_ROPE` → `grittycraft:grass_rope`

### 3.4 `ModularToolStats` 属性聚合公式

| `ToolType` | 基础伤害 `baseDamage` | 基础攻速 `baseAttackSpeed` |
| --- | --- | --- |
| `AXE` | `6.0F` | `-3.2F` |
| `SHOVEL` | `2.5F` | `-3.0F` |
| `SPEAR` | `4.0F` | `-2.6F` |
| `DAGGER` | `2.0F` | `-1.8F` |

对于给定 `ToolPartsComponent(head, handle, binding)`：
- `maxDamage = Math.max(1, Math.round(head.durability * handle.durabilityMultiplier * binding.durabilityMultiplier) + binding.durabilityBonus)`
  - 默认 `flint / branch / grass_rope`：`Math.round(160 * 1.0 * 1.05) + 12 = 180`
- `miningSpeed = head.miningSpeed * handle.speedMultiplier * binding.speedMultiplier`
  - 默认：`4.5F`
- `attackDamage = toolType.baseDamage + head.attackDamage`
  - 注：沿用阶段 1 `GrittyTiers.FLINT`（`attackDamageBonus = 1.5F`）与各工具基础值相加的语义，确保手感一致。
- `attackSpeed = toolType.baseAttackSpeed + handle.attackSpeedBonus`
- `incorrectBlocksForDrops = head.harvestLevelTag`

---

## 4. 工具物品行为与兼容细节

4 个模块化工具分别继承原版对应工具类（保证右键去皮、铲路径、武器判定、附魔类别等原版行为完整保留）：
- `ModularAxeItem extends AxeItem`
- `ModularShovelItem extends ShovelItem`
- `ModularSwordItem extends SwordItem`

构造时传入默认 `GrittyTiers.FLINT` 和 `new Item.Properties().stacksTo(1).durability(180)`，随后通过以下方法按当前 `ItemStack` 的 `grittycraft:tool_parts` 动态覆写：
- `getMaxDamage(ItemStack)` → `stats.maxDamage()`
- `getDestroySpeed(ItemStack, BlockState)` → 若 `state` 属于本工具 `Tool` 数据组件（`DataComponents.TOOL`）允许的加速方块，则返回 `stats.miningSpeed()`，否则返回 `1.0F`
- `isCorrectToolForDrops(ItemStack, BlockState)` → 判定 `state` 满足本工具适宜类别且不在 `stats.incorrectBlocksForDrops()` 中
- `getDefaultAttributeModifiers(ItemStack)` → 动态构建主手 `ATTACK_DAMAGE` 与 `ATTACK_SPEED` 属性修饰符
- `isValidRepairItem(ItemStack, ItemStack)` → 检查修理物品是否匹配 `head.repairIngredient()`
- `getName(ItemStack)` → 使用 `item.grittycraft.modular_tool.<type>` 与 `tool_material.grittycraft.<head_path>` 拼接显示名称（例如“燧石斧”）
- `appendHoverText(...)` → 显示头 / 柄 / 连结三种部件材质名称，以及耐久上限、挖掘速度、攻击伤害摘要

---

## 5. 工作台组装流程

1. 现有配方 `data/grittycraft/recipe/flint_{axe,shovel,spear,dagger}.json` 的 `result.id` 改为 `grittycraft:modular_{axe,shovel,spear,dagger}`。
2. 玩家在泥土工作台放入：
   - 3×3 合成格：对应刃（`HEAD`）+ 树枝（`HANDLE`）
   - 附加材料格：草绳（`BINDING`）
3. `DirtWorkbenchBlockEntity.tryStart(recipeId)` 在扣减材料前已拍摄 `activeInputs` 快照（含 9 个合成格 + 3 个附加格）：
   - 调用 `recipe.assemble(this.gridInput(), this.level.registryAccess()).copy()` 得到输出 `ItemStack`；
   - 若输出物品实现了 `ModularToolItem`，则调用 `ToolPartItems.applyPartsFromInputs(this.result, this.activeInputs)`：
     - 遍历 `activeInputs` 的 `0..8` 合成格，解析首个匹配 `HEAD` 和首个匹配 `HANDLE` 的物品；
     - 遍历 `activeInputs` 的 `9..11` 附加格，解析首个匹配 `BINDING` 的物品；
     - 若某槽位未找到匹配映射，则使用该槽位默认材质，写入 `ToolPartsComponent`。
4. 后台计时与取消退还逻辑完全沿用阶段 1 现有实现，取消时退还 `activeInputs` 快照里的原始部件。

---

## 6. 客户端分层渲染与本地化

### 6.1 模型与贴图
每个模块化工具模型 JSON（`assets/grittycraft/models/item/modular_<tool>.json`）：
```json
{
  "parent": "minecraft:item/handheld",
  "textures": {
    "layer0": "grittycraft:item/modular/<tool>_handle",
    "layer1": "grittycraft:item/modular/<tool>_head",
    "layer2": "grittycraft:item/modular/<tool>_binding"
  }
}
```
对应 12 张 16×16 灰度（白/灰阶）PNG 贴图放在 `assets/grittycraft/textures/item/modular/` 下，运行时由 `ToolClientColors` 根据 `ToolPartsComponent` 动态染色：
- `tintIndex == 0` → `handle.color()`
- `tintIndex == 1` → `head.color()`
- `tintIndex == 2` → `binding.color()`
- 其他 → `0xFFFFFFFF`

### 6.2 本地化（`en_us.json` / `zh_cn.json`）
新增键：
- `tool_material.grittycraft.flint` / `branch` / `grass_rope`
- `item.grittycraft.modular_tool.axe` / `shovel` / `spear` / `dagger`
- `tooltip.grittycraft.part.head` / `handle` / `binding`
- `tooltip.grittycraft.stats`（或分项 `tooltip.grittycraft.durability` / `speed`）

---

## 7. 边界与异常处理

- **缺少 `grittycraft:tool_parts` 组件**：如通过 `/give grittycraft:modular_axe` 获取物品时，自动回退 `ToolPartsComponent.DEFAULT`，不抛出异常且可正常渲染/使用。
- **未知材质 ID**：回退对应部件默认材质。
- **旧存档已有的 `flint_*` 工具**：物品保持注册可正常加载与使用，仅从创造栏隐藏。
- **动态属性与原版附魔/耐久损耗**：`getMaxDamage(ItemStack)` 返回计算值；`hurtAndBreak` 由原版基于 `getMaxDamage` 自动工作。
- **方块挖掘速度**：注意不能无差别返回 `stats.miningSpeed()`，否则斧头挖石头也变快；必须先判断 `DataComponents.TOOL` 规则。

---

## 8. 验证计划

1. **编译打包**：在 `JAVA_HOME=C:\Program Files\Java\jdk-21` 下执行 `gradlew.bat build --no-daemon`，确认 `BUILD SUCCESSFUL`。
2. **服务端冒烟**：执行 `gradlew.bat runServer`，确认日志出现 `GrittyCraft initialized`、`Loaded N recipes`，且无 `Parsing error loading recipe`。
3. **JSON 合法性**：校验所有新增/修改的模型与配方 JSON。
4. **手动实机检查项**（客户端 `runClient`）：
   - 泥土工作台放入 `*_blade` + `branch` + 附加格 `grass_rope` 可启动定时合成并产出 `modular_*`；
   - 合成中途取消，原始部件与附加材料完整退还；
   - 产出的工具名称（如“燧石斧”）、Tooltip（三部件 + 属性）、耐久 180、三层染色贴图正确；
   - `/give grittycraft:modular_axe`（无组件）不崩溃且显示默认外观与属性。
