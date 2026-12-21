# 选一套 MMCER 教学示例

适用 0.129.1。先在测试世界装一套，做出预期产物或看到预览后再扩展。目录名 `datapack` 在多份示例里重复，复制时给每个包取独立名称。

| 目标 | 示例与安装说明 | 在 MMCER 之外准备 | 怎么判断成功 |
|---|---|---|---|
| 第一次加工 | [圆石加工机](docs-quickstart/README.md) | 免供电版无需额外模组 | 1 圆石变 1 石头 |
| 加能源或改用脚本 | [供电 JSON 或 KubeJS](docs-quickstart/README.md) | FE 电源，脚本版另需 KubeJS 6 | 100 tick 共用 2000 FE |
| 给机器添加专属控制器和升级 | [整合包作者示例](pack-author/README.md) | 预注册需重启两端 | 专属方块可用，升级总线在结构中生效 |
| 练习重复段、标签与收尾段 | [分层加工机](docs-advanced/README.md) | FE 电源 | 0～3 层玻璃加金块封顶均可成型 |
| 只看预览 NBT | [箱子、旗帜和告示牌](preview-nbt/README.md) | 脚本版另需 KubeJS 6 | 查看蓝图中的显示效果，本例没有加工配方 |
| 扩展 GUI、模型与动画 | [客户端展示](client-scripts/README.md) | KubeJS 6，模型和动画另需 GeckoLib | 检查 GUI 信息与加工时的外观 |
| 加魔法资源 | [三套独立数据包](magic-resources/README.md) | 按包选 Botania、Nature’s Aura 或 Blood Magic 3 | 对照配方检查实际资源变化 |
| 消耗空气或余烬 | [气动工艺与余烬](pneumatic-embers/README.md) | 选对应模组和资源网络 | 检查压力条件或余烬消耗 |
| 查多台机器与工厂写法 | [综合数据包](../example-datapack/README.md) | 按配方准备资源及 FE | 用蓝图区分机器，分别测试输入输出 |

## 文件放置

- 数据包整个目录放到 `<世界>/datapacks/`。包根直接包含 `pack.mcmeta` 与 `data/`，不要把本页所在的 `examples/` 整体复制进去。
- 服务端配方脚本放 `kubejs/server_scripts/`。同一台机器有两套等价示例时选一套，避免同 ID 覆盖。
- 客户端展示脚本放 `kubejs/client_scripts/`，资源包放 `resourcepacks/`。两者分别重载。
- [不朽花冠聚合机](rainbow-garden/README-不朽花冠聚合机.md)是旧整合包的搭建案例，依赖该整合包的配置。公开目录只含说明。

[目录与重载](../docs/安装与重载.md) · [中文教程](../docs/README.md) · [English quickstart](../docs/en/Quickstart.md)
