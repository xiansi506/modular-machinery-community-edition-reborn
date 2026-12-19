# MMCER 0.128.3 构建与校验

2026-12-19 · Minecraft 1.20.1 · Java 17 · Forge · 协议 14

- 文件名为 modular-machinery-reborn-0.128.3.jar
- SHA-256 为 26aeb684e3e5863337d0b35c0bb403df67c7cbc1c9e3f7aa047ad58711405e94
- 使用 Gradle 8.1.1 构建并执行 reobfJar，生产包在运行 GameTest 之前单独保存。Forge 47.2.0 的两项必测均通过。
- Forge 47.4.29 单人测试所用文件与归档校验值一致。普通机器输出仓拆装、缺仓保存重进、配方书重载和原文页提示位置已验证。
- JEI 默认延迟下的拖放、删除、重新添加和保存已通过人工实测。导出配方通过静态校验。详见[更新记录](../../../modular-machinery-reborn/docs/归档/版本记录/更新记录-0.128.3.md)。
