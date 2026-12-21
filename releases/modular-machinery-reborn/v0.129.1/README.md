# MMCER 0.129.1 正式构建

2026-12-21 · Minecraft 1.20.1 · Forge 47.2.0 · Java 17 · 协议 14

[更新记录](../../../modular-machinery-reborn/docs/归档/版本记录/更新记录-0.129.1.md) · [SHA-256](SHA256.txt) · [正式版下载](https://github.com/xiansi506/modular-machinery-community-edition-reborn/releases/tag/v0.129.1)

归档文件为 `modular-machinery-reborn-0.129.1.jar`。使用 Gradle 8.1.1 和本地依赖执行 `build reobfJar`，取 `build/reobfJar/output.jar`。已检查压缩包、内置版本、中英文资源和正式包隔离。

独立测试目录使用相同源码，26 项 Forge GameTest 全部通过。覆盖工厂恢复、诊断、配方摘要序列化、结构变更拦截和预览翻页边界。负载用例累计产出 3200 件，消耗 640000 FE。本轮未执行多人和一小时连续运行测试。

归档包在单人隔离存档中复核了配方中文摘要、小窗口代码翻页和方块改变后的中文拦截提示。
