# GrittyCraft 美术 → 代码交接说明（Art-to-Code Handoff）

> 本文件由美术侧在每次新增/调整方块、模型、贴图或 UI 后同步更新，用于向代码组明确 BlockState 属性、模型/贴图契约、染色层规范与推荐碰撞箱。

---

## 1. 木桌 & 工作桌：与木及以上等级工作台无缝拼接（Multipart）

### 设计规格
- **桌面齐平高度**：`wooden_table`（`y = 12.5..15.0`）与 `work_table`（`y = 12.0..15.0`，下层隔板 `y = 4.5..5.5`）均已与木工作台模板 `template_workbench_table`（`y = 12.0..15.0`）像素级齐平。
- **拼接规则（代码组判定函数 `canConnectTo(BlockState neighbor)`）**：
  - 连接目标包含：
    1. `grittycraft:wooden_table`（木桌）
    2. `grittycraft:work_table`（工作桌）
    3. 所有 **木及以上等级的工作台**（即排除 `dirt_workbench`、`sand_workbench`、`red_sand_workbench`、`clay_workbench` 等 T1 泥土/沙土台；保留全部木质、石质、砖质、金属、合金工作台）。
  - *建议*：在方块标签 `data/grittycraft/tags/block/table_connectable.json` 或 Java 的 `WorkbenchTier` 判断中统一维护（如 `tier.ordinal() >= WOOD`）。

### BlockState 属性要求（已配置 `multipart`）
1. **`grittycraft:wooden_table`**（[wooden_table.json](file:///h:/IT/program/minecraft-mod/GrittyCraft/src/main/resources/assets/grittycraft/blockstates/wooden_table.json)）
   - 必须注册 4 个布尔属性：`BlockStateProperties.NORTH`, `EAST`, `SOUTH`, `WEST`（默认全 `false`）。
   - 渲染效果：
     - 桌面 `furniture/wooden_table_top` 始终渲染。
     - 4 条桌腿仅在相邻两侧均为 `false` 时渲染（例如 `north=false && west=false` 渲染西北腿）。
     - 4 条围裙横档仅在该侧为 `false` 时渲染。
   - 物品栏图标沿用独立完整模型 `models/item/wooden_table.json` → `block/wooden_table`。

2. **`grittycraft:work_table`**（[work_table.json](file:///h:/IT/program/minecraft-mod/GrittyCraft/src/main/resources/assets/grittycraft/blockstates/work_table.json)）
   - 必须注册 5 个属性：`BlockStateProperties.HORIZONTAL_FACING`（默认 `north`）+ `NORTH`, `EAST`, `SOUTH`, `WEST`（默认全 `false`）。
   - 渲染效果：
     - 桌面 + 中央下层隔板 `furniture/work_table_top` 始终渲染。
     - 4 条粗壮桌腿与外侧围裙按外露边自动显示/隐藏。
     - **下层置物隔板**在连接侧（`true`）自动拼接 `furniture/work_table_shelf_ext` 桥接。
     - **后沿工具挡条**（`furniture/work_table_backstop`）仅在 `facing` 的背面未连接时显示；**前置木工台钳与黄铜抽屉拉手**（`furniture/work_table_vise`）仅在 `facing` 的正面未连接时显示，避免穿模。

### 推荐碰撞箱（`VoxelShape`）
- `wooden_table` / `work_table`：`Block.box(0, 0, 0, 16, 15, 16)`（或组合桌面 `0,12,0,16,15,16` + 四角腿，保证玩家与掉落物精准落在 `y=15` 齐平桌面上）。

### 推荐 Java 拼接更新片段
```java
@Override
public BlockState getStateForPlacement(BlockPlaceContext ctx) {
    Level level = ctx.getLevel();
    BlockPos pos = ctx.getClickedPos();
    return this.defaultBlockState()
            .setValue(NORTH, canConnect(level.getBlockState(pos.north())))
            .setValue(EAST,  canConnect(level.getBlockState(pos.east())))
            .setValue(SOUTH, canConnect(level.getBlockState(pos.south())))
            .setValue(WEST,  canConnect(level.getBlockState(pos.west())));
}

@Override
protected BlockState updateShape(BlockState state, Direction dir, BlockState neighborState,
                                 LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
    if (dir.getAxis().isHorizontal()) {
        return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(dir), canConnect(neighborState));
    }
    return super.updateShape(state, dir, neighborState, level, pos, neighborPos);
}
```

---

## 2. 新增非完整工作与家具方块（其余 4 款）

均已配齐 `blockstates/<id>.json`（`facing=north/east/south/west`）、`models/block/<id>.json`、`models/item/<id>.json`、`loot_table/blocks/<id>.json`、中英文语言条目与 `0 Z-fighting` 校验：

| 方块 ID | 中文名 | BlockState 属性 | 推荐 VoxelShape（`Block.box`） | 用途提示 |
|---|---|---|---|---|
| `grittycraft:glue_maker` | 成胶器 | `HORIZONTAL_FACING` + `stage` (`0..2`) | `(1.5, 0, 0.4, 14.5, 12.2, 14.0)` | 三态制胶水台：`stage=0` 无胶空缸（熄火），`stage=1` 原料熬煮未成胶（浑浊颗粒+搅拌桨），`stage=2` 胶水已成（金琥珀胶液+滴胶+满槽） |
| `grittycraft:wooden_cabinet` | 木柜 | `HORIZONTAL_FACING` | `(0.4, 0, 0.4, 15.6, 15.6, 15.6)` | 非完整木质储物柜（可做容器方块实体） |
| `grittycraft:wooden_chair` | 椅子 | `HORIZONTAL_FACING` | `(2.0, 0, 2.0, 14.0, 16.0, 14.0)`（座面 `y=8.8`） | 可做坐下交互（座位高度 `0.55`） |
| `grittycraft:wooden_bench` | 板凳 | `HORIZONTAL_FACING` | `(1.0, 0, 3.5, 15.0, 8.6, 12.5)`（座面 `y=8.6`） | 低矮无靠背长凳（座位高度 `0.54`） |

### 成胶器（`glue_maker`）三态对接详情
- **BlockState**：`IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2)` + `HORIZONTAL_FACING`（已在 `blockstates/glue_maker.json` 配齐 12 种组合）：
  - `stage=0` → `grittycraft:block/glue_maker`（空缸，底部熄火）
  - `stage=1` → `grittycraft:block/glue_maker_raw`（放入原料熬煮中，未成胶）
  - `stage=2` → `grittycraft:block/glue_maker_ready`（胶水已成，可取胶，建议 `stage >= 1` 时光照 `6~9`）

---

## 5. 全部 5 款多方块炉子：未点燃（idle）vs 工作中（`_lit`）双态贴图与模型

- **默认模型已切换为未点燃状态**（暗炉膛、冷出铁口、暗控制窗、冷焦炉门），工作燃烧模型命名为 `<id>_lit.json`：

| 多方块组装方块 ID | 未点燃模型（默认） | 工作中点燃模型 |
|---|---|---|
| `brick_kiln` | `grittycraft:block/brick_kiln` | `grittycraft:block/brick_kiln_lit` |
| `coke_oven` | `grittycraft:block/coke_oven` | `grittycraft:block/coke_oven_lit` |
| `obsidian_basalt_furnace` | `grittycraft:block/obsidian_basalt_furnace` | `grittycraft:block/obsidian_basalt_furnace_lit` |
| `blast_furnace_assembly` | `grittycraft:block/blast_furnace_assembly` | `grittycraft:block/blast_furnace_assembly_lit` |
| `adv_blast_furnace_assembly` | `grittycraft:block/adv_blast_furnace_assembly` | `grittycraft:block/adv_blast_furnace_assembly_lit` |

- **代码组接入建议（二选一）**：
  1. **推荐（BlockState 切换）**：给 `MultiblockAssemblyBlock` 增加 `BlockStateProperties.LIT`（默认 `false`），在 `MultiblockRenderer.render()` 中传 `assemblyBlock.defaultBlockState().setValue(LIT, be.isLit())`，并更新 5 个 `blockstates/<id>.json` 按 `lit=false/true` 分流（同时移除 `MultiblockRenderer` 中此前针对焦炉的 `0.55F` 临时压暗代码）。
  2. **或直接按模型 ID 切换**：在 `ModelEvent.RegisterAdditional` 注册 5 个 `<id>_lit` 模型，在 `MultiblockRenderer` 根据 `be.isLit()` 切换 `BakedModel`。

---

## 6. 全 10 种木材家具变体、桌面 3D 杂物映射、工作桌抽屉与联动扩展 UI

### 6.1 10 种木材变体（共 50 款）
- 木材 ID：`oak`, `spruce`, `birch`, `jungle`, `acacia`, `dark_oak`, `mangrove`, `cherry`, `crimson`, `warped`
- 每种木材 `<w>` 均已配齐 5 款方块的贴图（`textures/block/furniture/<w>/`）、模型、BlockState、物品模型、掉落表与中英文语言条目：
  - `<w>_table`（木桌）、`<w>_work_table`（工作桌）、`<w>_cabinet`（木柜）、`<w>_chair`（椅子）、`<w>_bench`（板凳）

### 6.2 桌面 3D 杂物映射（`clutter=0..3`）与工作桌抽屉（`drawer=0..2`）
- **木桌（`wooden_table` / `<w>_table`）**与**工作桌（`work_table` / `<w>_work_table`）**的 `multipart` BlockState 已内置：
  - `IntegerProperty CLUTTER = IntegerProperty.create("clutter", 0, 3)`（桌面最多存 27 格 = 1 单箱）：
    - `clutter=0`：0 格占用（空桌面，**允许**在上方放置工作方块）
    - `clutter=1`：1~9 格占用（约 1/3 满，渲染 `furniture/table_clutter_1`：小木箱 + 布卷 + 陶罐）
    - `clutter=2`：10~18 格占用（约 2/3 满，渲染 `furniture/table_clutter_2`：增加图纸叠、金属锭与中号木箱）
    - `clutter=3`：19~27 格占用（满桌，渲染 `furniture/table_clutter_3`：双层木箱 + 麻袋 + 散件）
  - **互斥规则**：当 `clutter > 0`（桌面上已存放杂物）时，禁止在桌面正上方再放置工作方块；反之若上方已放有工作方块，该格桌面不可存杂物（工作桌**底部抽屉**仍可照常存物！）。
- **工作桌底部抽屉（仅 `work_table` / `<w>_work_table`）**：
  - `IntegerProperty DRAWER = IntegerProperty.create("drawer", 0, 2)`：
    - `drawer=0`：抽屉关闭（无物/默认平齐）
    - `drawer=1`：抽屉微开（有物，渲染 `furniture/work_table_drawer_1`）
    - `drawer=2`：抽屉半拉开满载（满物，渲染 `furniture/work_table_drawer_2`）

### 6.3 工作台联动 UI：响应式布局、裁剪与按需双向滚动条
1. **左侧桌面储物扩展面板**：`textures/gui/gui_table_extension.png`（`256×256`）
   - **响应式自适应视口（适配不同分辨率 / GUI 缩放）**：
     - 可用左宽 `availLeftW = leftPos - 6` → `visibleCols = clamp((availLeftW - 18) / 18, 2, 4)`；
     - 可用高度 `availH = Math.min(imageHeight, screenHeight - 24)` → `visibleRows = Math.min(totalRows, Math.max(3, (availH - 28) / 18))`；
     - 独立 `18×18` 单槽贴片位于 `(u=0, v=60, w=18, h=18)`，方便代码组按任意 `visibleCols × visibleRows` 动态拼装。
   - **按需裁剪与双向滚动条（未超出不显示，超出才裁剪并显示）**：
     - 渲染内容槽时用 `guiGraphics.enableScissor(clipX1, clipY1, clipX2, clipY2)` 严格裁剪超出中心区域的槽位与图标，渲染完立即 `disableScissor()`。
     - **上下滚动条**（仅 `totalRows > visibleRows` 时显示）：
       - 轨道 3 切片：`(u=96, v=0, w=10, h=32)`（上帽 `4px` + 中段拉伸 + 下帽 `4px`）
       - 滑块常态：`(u=110, v=0, w=8, h=18)`；悬停/拖动：`(u=122, v=0, w=8, h=18)`（带防滑横纹）
     - **左右滚动条**（仅 `totalCols > visibleCols` 时显示）：
       - 轨道 3 切片：`(u=96, v=36, w=32, h=10)`（左帽 `4px` + 中段拉伸 + 右帽 `4px`）
       - 滑块常态：`(u=96, v=50, w=18, h=8)`；悬停/拖动：`(u=118, v=50, w=18, h=8)`（带防滑竖纹）
2. **独立右键桌子箱子面板**：`textures/gui/gui_table_storage.png`（`176×166`，9×3 储物槽 `(8, 18)` + 玩家背包 `(8, 84)` + 快捷栏 `(8, 142)`）。
3. **顶部工作方块切换导航栏**：`textures/gui/gui_station_tabs.png`（`256×256`）
   - **中心区域裁剪**：以主界面宽度 `clipW = imageWidth - 12` 为裁剪窗口（`enableScissor(leftPos + 6, topPos - 30, leftPos + imageWidth - 6, topPos + 2)`）。
   - **按需左右滚动条**：
     - 当 `tabCount * 30 <= clipW` 时：**不显示**滚动条；
     - 当 `tabCount * 30 > clipW` 时：裁剪超出中心区的标签页，并在标签栏上方显示**左右滚动条**（同图集内置：轨道 `(u=0, v=36, w=32, h=10)`，滑块常态 `(u=36, v=37, w=18, h=8)`，悬停 `(u=58, v=37, w=18, h=8)`，同时支持滚轮左右滑动）。
   - **标签精灵**：未选中 `(0,0,28×26)`、悬停 `(32,0,28×26)`、激活无缝融合 `(64,0,28×30)`。

---

## 7. 新增绑扎材料：蜘蛛绳（`spider_rope`）
- **物品 ID**：`grittycraft:spider_rope`（中文：`蜘蛛绳`，英文：`Spider Rope`）
- **贴图与模型**：`textures/item/spider_rope.png`、`models/item/spider_rope.json`（与 `grass_rope`、`vine_rope` 同盘绳轮廓，银白珍珠蛛丝质感）。
- **代码组接入建议**：在 `GrittyItems` 注册 `SPIDER_ROPE`，加入 `grittycraft:ropes` 物品标签，并可配置为由原版蜘蛛丝（`minecraft:string`）编织合成（可作为更高耐久/更高阶绑扎辅料）。

---

## 8. 新增非完整工作方块：还原机（`seed_extractor`）与拆解器（`wood_disassembler`）

> **用户原话**：
> 制作工作方块（皆为非完整方块）：
> 1. 还原机（通过种植配方将种植结果可以还原为种子的机器）
> 2. 拆解器（可以将木制品完整还原，但是不还原绳子这种东西）

### 8.1 还原机（`grittycraft:seed_extractor`）
- **定位**：通过种植/作物配方将收获的农作物果实还原为对应种子（兼容原版及模组作物）。
- **模型与 BlockState**：`models/block/seed_extractor.json`（21 体素，0 Z-fighting）、`blockstates/seed_extractor.json`（`HORIZONTAL_FACING`）、`models/item/seed_extractor.json`、`loot_table/blocks/seed_extractor.json`。
- **推荐碰撞箱**：`Block.box(1.0, 0.0, 0.4, 15.8, 15.2, 14.0)`
- **专属 UI**：`textures/gui/gui_seed_extractor.png`（`176×166`，草木暖色主题）
  - 作物输入槽：`(44, 34)`（含原版小麦轮廓底纹）
  - 还原进度箭头：`(74, 35, 22×15)`
  - 种子输出槽（2 格，主种子 + 副产物/额外种子）：`(109, 24)`、`(109, 46)`（含原版种子轮廓底纹）
  - 玩家背包：`(8, 84)`，快捷栏：`(8, 142)`

### 8.2 拆解器（`grittycraft:wood_disassembler`）
- **定位**：可将木制品按合成配方完整拆解还原为木质原料（木板、原木、木棍、台阶等），但**过滤不还原绳子（`grittycraft:ropes`）、胶水（`grittycraft:glues`）等绑扎/粘合类消耗品**。
- **模型与 BlockState**：`models/block/wood_disassembler.json`（17 体素，0 Z-fighting）、`blockstates/wood_disassembler.json`（`HORIZONTAL_FACING`）、`models/item/wood_disassembler.json`、`loot_table/blocks/wood_disassembler.json`。
- **推荐碰撞箱**：`Block.box(0.4, 0.0, 0.4, 15.6, 15.6, 15.6)`
- **专属 UI**：`textures/gui/gui_wood_disassembler.png`（`176×166`，深色工坊云杉+铸铁主题）
  - 木制品输入槽：`(30, 35)`
  - 拆解进度箭头：`(58, 35, 22×15)`
  - 3×3 返还木料输出格：起始 `(92, 17)`，步长 `18px`（`3×3` 共 9 格，支持完整承接 3×3 木制品配方返还）
  - 玩家背包：`(8, 84)`，快捷栏：`(8, 142)`
- **兼容性提示**：两款方块均为可放置在相连木桌/工作桌上的工作方块，可接入第 6.3 节的顶部工作站切换导航栏。

---

## 9. 成胶器专属 UI（`gui_glue_maker.png`）

> **用户原话**：
> 成胶器ui:需要水和材料，和一个搅拌的，经过一段时间变成胶水

- **贴图路径**：`textures/gui/gui_glue_maker.png`（`256×256` 图集，主面板 `176×166`，红铜+暖木工坊风格，内置动态进度与水位精灵）
- **槽位与动态条精确像素坐标**：
  - **左侧储水槽**：`(x=14, y=20, w=16, h=52)`；水位填充精灵位于同图集 `(u=180, v=20, w=16, h=52)`（按 `waterMb / maxWaterMb` 自下而上裁切绘制）
  - **倒水桶槽**：`(38, 54)`（原版铁桶轮廓底纹，放入水桶可往左侧储水槽注水并返还空桶）
  - **材料输入槽（2 格）**：`(38, 22)`、`(58, 22)`（原版骨头轮廓底纹，放骨头/骨粉/树脂/粘液等熬胶原料）
  - **搅拌工具槽（1 格）**：`(58, 54)`（原版木棍轮廓底纹，放搅拌棒/木桨/搅拌工具，工作时可消耗耐久）
  - **熬煮搅拌进度箭头**：`(x=85, y=37, w=22, h=15)`；金琥珀填充精灵位于 `(u=180, v=0, w=22, h=15)`
  - **搅拌工作指示图标**：`(x=90, y=56, w=12, h=12)`；工作中亮起精灵位于 `(u=180, v=76, w=12, h=12)`
  - **成品胶水输出槽**：`(124, 36)`（居中在 `26×26` 大输出框内，带胶水轮廓底纹）
  - **玩家背包 / 快捷栏**：`(8, 84)` / `(8, 142)`
- **与三态模型联动**：
  - 无水/无料且无成品 → `stage=0`（空缸）
  - 放入水 + 材料 + 搅拌工具正在熬煮中 → `stage=1`（原料未成胶）
  - 输出槽有成品胶水 → `stage=2`（金琥珀满胶可取）

---

## 3. 解耦金属桶体系（支持任意金属 × 溶液 / 6 种原版水生生物）

- **`layer0`（`tintIndex = 0`）**：`grittycraft:item/metal_bucket_empty`（白亮归一化原版桶身，按桶金属颜色染色）。
- **`layer1`（`tintIndex = 1`）**：
  - 空桶：模型 `models/item/metal_bucket.json`（无 `layer1`）
  - 普通液体：模型 `models/item/metal_bucket_liquid.json`（`tintIndex=1` 传液体颜色，如水/杂酚油）
  - 熔融液体：模型 `models/item/metal_bucket_molten.json`（`tintIndex=1` 传 `MoltenMetal.color()`）
  - 水生生物（6 款）：模型 `models/item/metal_bucket_{cod,salmon,pufferfish,tropical_fish,axolotl,tadpole}.json`（`tintIndex=1` 必须返回 `0xFFFFFFFF` 保持鱼类原色！）

---

## 4. 焦炉（`coke_oven`）最新 UI 与副产物素材

- **3×3×3 多方块模型**：`models/block/multiblock/template_coke_oven_3x3x3.json`（已配 `coke_oven.json`、`blockstates/coke_oven.json`）。
- **专属 UI**：`textures/gui/gui_coke_oven.png`（`176×178`）
  - 左侧**无温度条**（`tempX=-1`）
  - 4 煤料输入槽（原版煤炭底纹）：`{{17, 23}, {41, 23}, {17, 43}, {41, 43}}`
  - 点火槽（原版打火石底纹）：`(43, 65)`，火焰 `(25, 66)`
  - 2 焦炭输出槽：`{{91, 25}, {91, 45}}`
  - **接油桶槽（原版铁桶底纹）**：`(91, 65)`
  - 右侧杂酚油液槽：`tank(119, 22, 42, 60)`（液面贴图 `textures/block/fluid/creosote_still.png`）
- **副产物物品贴图与模型**：`creosote_bucket`（仿原版水桶液面）、`coal_tar`、`coke_ash`。
