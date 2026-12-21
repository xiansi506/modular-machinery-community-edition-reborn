# 开发与构建

当前源码 **0.129.1／协议 14**。[版本记录](../归档/版本记录/更新记录-0.129.1.md) · [历史版本](../归档/README.md)

| 资料 | 用途 |
|---|---|
| [代码导览](代码阅读导览.md) | 代码入口和调用链 |
| [注册表对照](注册表对照.md) | 注册 ID 与格式 |
| [事件 API](事件API.md) | Java 附属模组接口 |
| [资源事务契约](资源事务契约.md) | 支持的端口与安全拒绝范围 |
| [小数并行搜索契约](小数并行搜索契约.md) | 精度、候选搜索和预算边界 |
| [开发注意事项](../../../注意事项.md) | 版本、构建与发布要求 |

使用 Java 17：`./gradlew clean build --offline --no-daemon -Puse_local_deps=true`。本地模式需准备 build.gradle 列出的依赖；默认 Maven 模式从对应官方仓库下载。`libs/` 依赖与构建 JAR 不提交到 Git。核对 reobf 和归档 SHA-256；Gradle test NO-SOURCE 不等于游戏测试。

最近交付见[版本索引](../../../releases/modular-machinery-reborn/README.md)。玩家和作者请读[教程与注意事项](../README.md)。本地原始审计日志／夹具不作为使用教程，也不全部随仓库发布。

## 重载与配方编辑器回归

在 `modular-machinery-reborn/` 下用 Java 17 和 Gradle 8.1.1，先运行 `gradle clean build`，再单独运行 `gradle -I gametest.gradle runGameTestServer`。Windows 可用 `.\gradlew.bat` 替换 `gradle`。已准备本地依赖时可加 `-Puse_local_deps=true`。每次运行在 `build/gametest-world/` 下建立独立子目录，避免百台工厂测试读入旧仓室。需要留存的日志请在下一次 `clean` 前备份。

[测试入口](../../gametest.gradle)只在此测试命令中加载 `src/gameTest`。正式构建不要传入这个初始化脚本。检查日志中的测试数量、失败数和构建结果。现有用例覆盖构造中断和监听器异常后的清理、同一管理器重试、物品报错字段及闪电档位摘要。工厂测试还覆盖双线程各四并行断电恢复、反复拆修、满仓末刻恢复、修改配方输出、运行中增减升级和百台工厂数量核对。自动化通过控制器保存与加载模拟读档，实际退回主菜单、手动拆仓掉落、界面和真实 ME 网络需另行验证。

## 自动回归

[工作流](../../../.github/workflows/mmcer.yml)在推送或拉取请求涉及 `modular-machinery-reborn/` 或工作流自身时运行。也可在 [Actions 页面](https://github.com/xiansi506/modular-machinery-community-edition-reborn/actions/workflows/mmcer.yml)选择 **Run workflow** 手动触发。运行状态以对应提交的检查结果为准。

Ubuntu 环境使用 Java 17 和 Gradle 8.1.1。先校验免供电示例，再构建正式包并检查 `build/reobfJar/output.jar` 是否混入测试类或结构夹具，最后单独运行 Forge GameTest，要求至少两项必测用例通过。工作流只读仓库，不发布版本。`ci/mmcer.yml` 是 0.128.1 发布时的历史模板，维护时以根目录的工作流为准。
