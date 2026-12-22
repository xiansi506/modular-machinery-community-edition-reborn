# Modular Machinery: Community Edition Reborn（MMCER）

[![MMCER regression](https://github.com/xiansi506/modular-machinery-community-edition-reborn/actions/workflows/mmcer.yml/badge.svg?branch=main)](https://github.com/xiansi506/modular-machinery-community-edition-reborn/actions/workflows/mmcer.yml)

**Minecraft 1.20.1 · Forge · Java 17 · MMCER 1.0.0**

MMCER 让整合包作者用 JSON 或 KubeJS 设计多方块机器。你可以指定每个方块的位置，设置加工时间和材料消耗，再让工厂同时运行多条配方。模组提供控制器、仓口和工具，具体机器由整合包定义。

**[下载 MMCER 1.0.0](https://github.com/xiansi506/modular-machinery-community-edition-reborn/releases/download/v1.0.0/modular-machinery-reborn-1.0.0.jar)** · [SHA-256](https://github.com/xiansi506/modular-machinery-community-edition-reborn/releases/download/v1.0.0/SHA256.txt) · [发行说明](https://github.com/xiansi506/modular-machinery-community-edition-reborn/releases/tag/v1.0.0)

[中文教程](modular-machinery-reborn/docs/README.md) · [English](modular-machinery-reborn/docs/en/README.md) · [示例文件](modular-machinery-reborn/examples/README.md) · [开发与构建](modular-machinery-reborn/docs/开发/README.md)

## 整合包作者从这里开始

第一次使用时，准备一个允许命令的创造世界。只要 MMCER 和文本编辑器，就能做出一台三格宽的圆石加工机。

1. [搭建结构](modular-machinery-reborn/docs/使用说明.md#第一课-创建机械)　控制器朝北，西侧放物品输入仓，东侧放物品输出仓。
2. [写第一条配方](modular-machinery-reborn/docs/使用说明.md#第二课-创建配方)　放入 1 个圆石，约 5 秒后取出 1 个石头。
3. [添加第二条配方](modular-machinery-reborn/docs/KJS-配方指南.md#用第二条配方验证自己改对了)　保留原结构，让同一台机器也能把沙子加工成玻璃。

## 创作与自动化

| 想做什么 | 从哪里开始 |
|---|---|
| 在游戏里设计机器和配方 | [结构构造工具](modular-machinery-reborn/docs/建造选择工具.md) · [可视化配方编辑器](modular-machinery-reborn/docs/可视化配方编辑器.md) |
| 给玩家展示结构和材料 | [蓝图、投影与 JEI 预览](modular-machinery-reborn/docs/进阶/结构预览.md) |
| 让工厂同时处理多份原料 | [并行、工厂和配方锁定](modular-machinery-reborn/docs/使用说明.md#六并行工厂与配方锁定) |
| 用环境条件或脚本改变加工行为 | [环境传感器](modular-machinery-reborn/docs/KJS-配方指南.md#环境传感器) · [服务端脚本](modular-machinery-reborn/docs/进阶/高级脚本指南.md) |
| 接入仓储、能源或魔法网络 | [ME 自动化](modular-machinery-reborn/docs/联动/ME自动化指南.md) · [全部联动教程](modular-machinery-reborn/docs/README.md#联动教程) |

## 教程与注意事项

- [安装与重载](modular-machinery-reborn/docs/安装与重载.md)　游戏内工具导出的文件需要放入相应目录后才会生效。
- [已有存档升级](modular-machinery-reborn/docs/安装与重载.md#升级已有世界)　先在副本里检查仓内数量、锁定配方和在制任务。客户端与服务端保持同一版本，通信协议为 14。
- [加工停住时先看什么](modular-machinery-reborn/docs/已知限制.md#加工停住时先看什么)　1.0.0 会在开工前检查必出物品和流体的空间。若加工中途堵仓，先给产物腾出位置。

## 可选联动模组

按需安装对应的 **Minecraft 1.20.1 / Forge** 版本，并满足各模组自身依赖。具体操作见[联动教程](modular-machinery-reborn/docs/README.md#联动教程)。

| 模组 | 联动内容 |
|---|---|
| JEI（Just Enough Items） | 机器配方浏览、多方块结构预览、材料表和资源需求显示 |
| KubeJS 6 | 定义机器与配方，提供服务端生命周期事件和客户端 GUI／模型／动画脚本 |
| Applied Energistics 2（AE2） | 统一 ME 输入／输出总线、ME机械样板供应器、ME机械样板镜像及物品／流体自动化 |
| AE2 Lightning Tech（AE2 闪电科技） | ME 闪电输入／输出仓、两档闪电配方和 JEI 数量提示 |
| Mekanism | 气体配方、仓口气体存储／传输和 JEI 气体贴图 |
| Applied Mekanistics 1.4.3 | 配合 AE2 与 Mekanism，为 ME 总线和加工样板接入气体 |
| Botania（植物魔法） | 魔力输入／输出仓及魔力网络接口 |
| Nature’s Aura（自然灵气） | 真实环境灵气、类型与阈值控制，以及 JEI 绿色灵气条 |
| Blood Magic 3（血魔法 3） | 绑定血球与 SoulNetwork 的 LP，以及区块恶魔意志资源 |
| Flux Networks（通量网络） | 普通仓 long 能源接口；八级无线能源输入／输出仓直接入网，原生选网与权限 |
| Draconic Evolution（龙之研究） | 通过 Brandon’s Core 的 OP／long 能源接口连接能量仓 |
| Jade | 仓口能量／流体信息、控制器与工厂线程能量读数 |
| GeckoLib | 自定义控制器模型与动画，全亮、透明及光晕效果 |
| PneumaticCraft: Repressurized（气动工艺） | 压缩空气输入／输出仓、压力／真空条件、一次性及逐 tick 空气需求 |
| [Embers Rekindled（余烬复刻版）](https://github.com/RCXcrafter/EmbersRekindled) | Ember 输入／输出仓、小数能量结算与余烬传输接口 |


## 下载与验证

[1.0.0 更新记录](modular-machinery-reborn/docs/归档/版本记录/更新记录-1.0.0.md) · [全部发行版](https://github.com/xiansi506/modular-machinery-community-edition-reborn/releases) · [文件校验方法](releases/README.md) · [历史构建索引](releases/modular-machinery-reborn/README.md)

## 项目贡献者

| 贡献者 | 参与内容 |
|---|---|
| [xiansi506](https://github.com/xiansi506) | 项目维护、需求设计与发布 |
| [Codex](https://github.com/codex)（OpenAI AI 开发助手） | AI 辅助功能移植、代码审查与问题修复、回归验证、中英文文档整理 |

## 致谢

- 感谢 [Modular Machinery: Community Edition（MMCE）](https://github.com/NovaEngineering-Source/ModularMachinery-Community-Edition) 的 **KasumiNova、youyihj、ikexing** 及所有社区贡献者。社区版的开源代码、资源与功能设计，是本项目进行 1.20.1 移植的基础。
- 感谢原版 Modular Machinery 的 **HellFirePvP** 与美术作者 **wiiv**，为模块化机械提供最初的框架与美术资源。
- 感谢 [咕咕工具（GuGu Utils）](https://github.com/ParaParty/gugu-utils) 的 **WarmthDawn、yuedu233_、Month_Hare** 及派瑞派对团队，提供资源联动与 JEI 显示的开源实现。本项目自然灵气条的绘制／贴图，以及气动工艺、余烬联动的适配，受益于这些工作。

来源、资源使用与许可证说明见 [NOTICE.md](modular-machinery-reborn/NOTICE.md)。

## 许可证与来源

**GPL-3.0**（见 [LICENSE](modular-machinery-reborn/LICENSE)）。

本模组是 **Modular Machinery: Community Edition**（上游为 GPL-3.0）的移植版；因上游采用 copyleft 许可证，本移植版同样以 GPL-3.0 发布。来源、修改声明与第三方依赖见 [NOTICE.md](modular-machinery-reborn/NOTICE.md)。


维护者入口：[开发与构建](modular-machinery-reborn/docs/开发/README.md) · [历史归档](modular-machinery-reborn/docs/归档/README.md)。
