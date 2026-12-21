# Modular Machinery: Community Edition Reborn（MMCER）

**Minecraft 1.20.1 / Forge / Java 17 · 0.129.2 · 协议 14**

[0.129.2 更新记录](docs/归档/版本记录/更新记录-0.129.2.md)。

自定义多方块机械框架，支持结构、配方、并行、工厂线程、升级和资源联动。[项目主页与联动清单](../README.md) · [中文简介](docs/简介.md) · [English](docs/en/Introduction.md)。

## 整合包作者从这里开始

第一次用 MMCER，先装[免供电入门包](examples/docs-quickstart/README.md)，按[搭建图](docs/使用说明.md#先做出第一块石头)摆三个方块。看到 1 圆石变成 1 石头后，再[加一条沙子制玻璃配方](docs/KJS-配方指南.md#用第二条配方验证自己改对了)。

[教程目录](docs/README.md) · [示例与依赖](examples/README.md) · [文件放置和重载](docs/安装与重载.md) · [发布前检查](docs/已知限制.md#发布前检查) · [English quickstart](docs/en/Quickstart.md)

| 内容 | 入口 |
|---|---|
| 安装与重载 | [安装说明](docs/安装与重载.md) |
| 创建机器 | [使用说明](docs/使用说明.md) · [字符结构写法](docs/使用说明.md#字符结构写法) · [入门示例](examples/docs-quickstart/README.md) |
| 查看多方块材料 | [JEI 与蓝图预览的滚动材料表](docs/进阶/结构预览.md) |
| JSON／KubeJS 配方 | [配方指南](docs/KJS-配方指南.md) |
| **环境传感器** | [为配方添加场地、时间、天气和月相条件](docs/KJS-配方指南.md#环境传感器) |
| **闪电科技** | [ME 闪电仓、高压和极高压配方](docs/KJS-配方指南.md#闪电科技) · [English](docs/en/Introduction.md#ae2-lightning-tech) |
| **控制器配方锁定** | [选定配方、查看等待原因和恢复自动](docs/使用说明.md#六并行工厂与配方锁定) |
| **独立配方编辑器物品** | [简易材料格、JEI 拖入、数量滚轮与高级编辑](docs/可视化配方编辑器.md) |
| **结构构造工具** | [导出坐标 JSON 或字符图 JSON](docs/建造选择工具.md) |
| **无线能源仓** | [直接加入 Flux Networks](docs/联动/能源与特殊渲染.md) |
| 注意事项 | **[已知限制与升级边界](docs/已知限制.md)** |
| 全部资料 | [教程目录](docs/README.md) · [English](docs/en/README.md) |

使用创作工具需要创造模式和权限等级 2。保存后从服务端取回文件，按[安装说明](docs/安装与重载.md#文件应该放哪里)放入对应目录，再执行 `/reload`。

0.129.1 补充暂停原因，修复可选联动诊断、配方编辑和结构预览问题。[版本记录](docs/归档/版本记录/更新记录-0.129.1.md)

0.129.0 工厂缺件时保留已开工的任务。修好原结构后，普通线程与核心线程都能继续加工。[版本记录](docs/归档/版本记录/更新记录-0.129.0.md)

0.128.3 普通机器缺仓时暂停，修好原结构后继续加工。编辑器会指出缺失的方向或输出物品。[版本记录](docs/归档/版本记录/更新记录-0.128.3.md)

0.128.2 修复配方编辑器首次打开时 JEI 列表可能为空的问题。机器投影仪会用红框标出当前层放错的方块。[版本记录](docs/归档/版本记录/更新记录-0.128.2.md)

[许可证](LICENSE) · [来源与致谢](NOTICE.md) · [开发与构建](docs/开发/README.md) · [历史归档](docs/归档/README.md)。
