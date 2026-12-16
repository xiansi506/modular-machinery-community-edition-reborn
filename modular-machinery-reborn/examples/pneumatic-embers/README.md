# 气动工艺与余烬教学包

适用 **MMCER 0.128.1 / Minecraft 1.20.1 / Forge**，协议 **14**。两个示例可独立安装。

## 同一种资源只选一个入口

| 依赖及玩法 | 数据包 | 替代脚本 | 蓝图命令 |
|---|---|---|---|
| PneumaticCraft: Repressurized 6.0.23 及依赖，先一次性耗气，再持续耗气 | [气动包](pneumatic-datapack/) | [pneumatic.js](kubejs/pneumatic.js) | `/mm-get_blueprint compat_demo:pneumatic_processor` |
| Embers Rekindled 1.20.1-1.4.7 及依赖，消耗 100.5 Ember | [余烬包](embers-datapack/) | [embers.js](kubejs/embers.js) | `/mm-get_blueprint compat_demo:embers_processor` |

1. 数据包整个目录复制到 `<世界>/datapacks/`，包根直接包含 `pack.mcmeta` 和 `data/`。选脚本时安装 KubeJS 6 及依赖，将对应的 `.js` 放到实例的 `kubejs/server_scripts/`。
2. 执行 `/reload`，检查日志并按表中命令取蓝图。普通控制器朝北，西侧放物品输入仓，东侧放物品输出仓，下方放对应的资源输入仓。
3. 接好资源网络，投入 1 圆石，观察石头产出和资源消耗。气动示例可以再把石头放回输入仓，测试持续耗气的平滑石配方。

气动示例需要先连接管道供压；第一条配方扣费前至少 4.5 bar，第二条每 tick 都要求至少 4.5 bar。余烬示例需要接收器连接真正的 Ember 传输网络。两者都不能只放仓口而不供资源。

这些是配方格式示例，未随 JAR 自动加载。离线解析／接口验证不代表完整实机通过。完整字段、输出方法和验证边界见 [中文说明](../../docs/联动/气动工艺与余烬.md)／[English](../../docs/en/PneumaticCraft-and-Embers.md)。
