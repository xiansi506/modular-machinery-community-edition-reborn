# 开发与构建

当前源码 **1.0.0／协议 14**。[版本记录](../归档/版本记录/更新记录-1.0.0.md) · [历史版本](../归档/README.md)

| 资料 | 用途 |
|---|---|
| [代码导览](代码阅读导览.md) | 代码入口和调用链 |
| [注册表对照](注册表对照.md) | 注册 ID 与格式 |
| [事件 API](事件API.md) | Java 附属模组接口 |
| [资源事务契约](资源事务契约.md) | 支持的端口与安全拒绝范围 |
| [小数并行搜索契约](小数并行搜索契约.md) | 精度、候选搜索和预算边界 |
| [开发注意事项](../../../注意事项.md) | 版本、构建与发布要求 |

## 从干净源码构建

安装 **JDK 17**，确认 `JAVA_HOME` 指向该 JDK 的根目录。克隆仓库后进入 `modular-machinery-reborn/`，这里有 `build.gradle` 和两个启动脚本。首次构建需要联网。脚本会下载并校验 Gradle 8.1.1，再从公开仓库解析 Forge 和编译依赖。无需安装全局 Gradle，也无需创建 `libs/`。

### Windows PowerShell

```powershell
.\gradlew.bat --version
.\gradlew.bat --no-daemon clean build reobfJar
```

### Linux 和 macOS

```sh
./gradlew --version
./gradlew --no-daemon clean build reobfJar
```

核对 `--version` 中的 JVM 为 17。使用源码 ZIP 且解压后缺少执行位时，先在项目目录运行 `chmod +x gradlew`。构建完成后在 `build/reobfJar/output.jar` 取正式模组，测试时确保实例只启用这一份 MMCER。

已有缓存的环境可选用 `--offline`。仅当备齐 [build.gradle](../../build.gradle) 本地分支所列依赖时才加 `-Puse_local_deps=true`。首次构建遇到依赖下载错误时，先检查日志中失败的仓库地址和依赖坐标。

## 重载与配方编辑器回归

完成正式构建后，在同一目录单独运行测试。Windows 使用 `.\gradlew.bat --no-daemon -I gametest.gradle runGameTestServer`，Linux 和 macOS 使用 `./gradlew --no-daemon -I gametest.gradle runGameTestServer`。普通 `build` 中的 `test NO-SOURCE` 不能证明 Forge 用例通过。

[测试脚本](../../gametest.gradle)会加载 `src/gameTest`，每次新建独立测试世界。正式打包不要带这个脚本。运行 `clean` 前先将要保留的测试日志移出 `build/`。游戏界面、真实网络联动和长时间运行仍需实机检查。

## 自动回归

[GitHub Actions](../../../.github/workflows/mmcer.yml) 在项目、根目录 README、Git 属性或工作流变更时运行，也可从 [Actions 页面](https://github.com/xiansi506/modular-machinery-community-edition-reborn/actions/workflows/mmcer.yml) 手动触发。

| 环境 | 检查内容 |
|---|---|
| Windows、macOS | 启动仓库自带的 Gradle Wrapper，用 Java 17 编译源码 |
| Linux | 启动 Wrapper，校验圆石配方，构建正式包，检查版本和测试文件隔离，再运行 Forge GameTest |

[校验程序](../../ci/verify.py)要求至少 38 项必测通过，并检查满仓保护、已扣料任务恢复、配方导出等 13 个关键方法仍声明为必测。Forge 日志报告的是通过总数，方法声明检查独立进行。新增必测时同步维护基线。工作流仅有仓库读取权限，不会发布版本。

[版本归档](../../../releases/modular-machinery-reborn/README.md) · [整合包开发教程](../README.md)
