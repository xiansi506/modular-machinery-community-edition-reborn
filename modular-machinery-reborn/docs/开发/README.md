# 开发与构建

当前源码 **0.128.1／协议 14**。已完成的修复、验收与旧交接移入开发记录归档。最新构建和验收边界见版本记录。[开发记录归档](../归档/开发记录/README.md) · [版本记录](../归档/版本记录/更新记录-0.128.1.md)

| 资料 | 用途 |
|---|---|
| [当前交接](交接-2026-10-23.md) | 版本、已交付范围、验证边界与继续工作约束 |
| [代码导览](代码阅读导览.md) | 代码入口和调用链 |
| [注册表对照](注册表对照.md) | 注册 ID 与格式 |
| [事件 API](事件API.md) | Java 附属模组接口 |
| [资源事务契约](资源事务契约.md) | 支持的端口与安全拒绝范围 |
| [小数并行搜索契约](小数并行搜索契约.md) | 精度、候选搜索和预算边界 |
| [创作者工具计划](创作者工具计划.md) | 工具范围与待实机事项 |
| [后续移植计划](后续移植计划.md) | 既有范围记录，后续修改需按新请求确定 |
| [开发注意事项](../../../注意事项.md) | 版本、构建与发布要求 |

使用 Java 17：`./gradlew clean build --offline --no-daemon -Puse_local_deps=true`。本地模式需准备 build.gradle 列出的依赖；默认 Maven 模式从对应官方仓库下载。`libs/` 依赖与构建 JAR 不提交到 Git。核对 reobf 和归档 SHA-256；Gradle test NO-SOURCE 不等于游戏测试。

最近交付见[版本索引](../../../releases/modular-machinery-reborn/README.md)。玩家和作者请读[教程与注意事项](../README.md)。本地原始审计日志／夹具不作为使用教程，也不全部随仓库发布。

## 重载与配方编辑器回归

在 `modular-machinery-reborn/` 下用 Java 17 和 Gradle 8.1.1，先运行 `gradle clean build`，再单独运行 `gradle -I gametest.gradle runGameTestServer`。Windows 可用 `.\gradlew.bat` 替换 `gradle`。已准备本地依赖时可加 `-Puse_local_deps=true`。测试世界位于 `build/gametest-world/`，仅供测试使用。

[测试入口](../../gametest.gradle)只在此测试命令中加载 `src/gameTest`。正式构建不要传入这个初始化脚本。检查日志中的测试数量、失败数和构建结果。现有用例覆盖构造中断和监听器异常后的清理、同一管理器重试、物品报错字段及闪电档位摘要。界面、联机和真实 ME 网络需另行验证。

[GitHub Actions 模板](../../ci/mmcer.yml)包含静态检查、正式构建和隔离测试。具有工作流写入权限的维护者可将它复制到仓库根目录的 `.github/workflows/mmcer.yml` 启用。仅存放在 `ci/` 时不会触发自动运行。
