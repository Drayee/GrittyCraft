# GrittyCraft

一个面向 **Minecraft NeoForge 1.21.1** 的硬核生存模组，用更真实、更复杂的制作流程替代原版的一键合成。

## 特性

- **土工作台**：开局先做土工作台，配方支持摆位（pattern）与耗时合成（workbench 配方类型）
- **材料链**：草绳、藤绳、树胶、血胶等基础材料
- **燧石打磨**：把石块打磨成燧石工具/部件
- **模块化工具**：工具由「刃 + 柄 + 绑带」组成，材质以数据组件存储
  - 刃材质：燧石、铜、锡、青铜、铁、钢、黄铜、银、金、铅、镍
  - 柄材质：树枝、软枝、橡木、云杉木、白桦木、丛林木、金合欢木、深色橡木、红树木、樱花木、竹、绯红菌木、诡异菌木
  - 工具类型：斧、铲、镐、锄、矛、匕首
- **制作工具**：锤、锯、刀、锉、凿、钳、扳手、卡尺、直角尺、焊枪、铁皮剪等 14 种
- **移除原版工作台类方块**，后续会加入筛子、金属加工等玩法

## 环境要求

- Minecraft **1.21.1**
- NeoForge **21.1.x**（开发基线 21.1.268）
- Java **21**

## 构建

```bash
./gradlew build
```

构建产物位于 `build/libs/`。

## 开发运行

```bash
# 启动客户端（开发环境）
./gradlew runClient

# 启动服务端（开发环境）
./gradlew runServer
```

## 目录结构

```
src/main/java/com/grittycraft/      模组源码
  registry/                        物品、方块、创造栏、配方等注册
  tool/                            模块化工具：ToolType、ToolMaterials、Blades、Handles 等
  processing/                      制作工具与加工逻辑
  recipe/ / menu/ / block/ ...     工作台配方、菜单与方块逻辑
src/main/resources/
  assets/grittycraft/              模型、贴图、语言文件
  data/grittycraft/                配方、标签
```

## 说明

- 当前版本：`0.1.0-SNAPSHOT`（开发中）
- 基于 NeoForge ModDevGradle 构建
