# 客户端 GUI、模型与动画示例

[示例目录](../README.md) · [客户端脚本指南](../../docs/进阶/客户端脚本指南.md)

先给一台能运行的压机加 GUI 信息，再看加工动画。使用 MMCER 和 KubeJS 6，模型与动画还需 GeckoLib。仅测试 GUI 信息时可跳过资源包。

## 文件分别装在哪里

| 来源 | 复制到 | 更新方式 |
|---|---|---|
| [datapack/](datapack/) 内的 `pack.mcmeta` 和 `data/` | `<世界>/datapacks/reborn-client-demo/` | `/reload` |
| [resourcepack/](resourcepack/) 内的 `pack.mcmeta` 和 `assets/` | 每个客户端的 `resourcepacks/reborn-client-demo/` | 在资源包菜单启用并刷新 |
| [mm_client_presentation.js](kubejs/client_scripts/mm_client_presentation.js) | 每个客户端的 `kubejs/client_scripts/` | `/kubejs reload client_scripts` |

## 从空闲切换到工作

1. 用 `/mm-get_blueprint client_demo:press` 查看结构。普通控制器朝北，**东侧物品输入仓、西侧物品输出仓**。本例的摆放方向与圆石加工机相反。
2. 打开控制器看新增信息。往东侧放入 1 铁锭，等待 100 tick，在西侧取出 1 金锭。此配方无需 FE。
3. 装了 GeckoLib 和资源包时，分别观察空闲、加工中和取出产物后的外观。

控制器界面增加客户端信息行。控制器上方显示一个方块模型：空闲用普通外壳贴图，运行时改为电路外壳贴图并转动。示例复用模组自带贴图，不需要额外图片。模型成功显示后会隐藏底部原控制器模型；输入／输出仓默认保留。将机器 JSON 中的 `hide-components-when-formed` 改为 `true`，可以同时隐藏两个仓的外观，端口和交互继续工作。详见 [世界模型隐藏](../../docs/进阶/世界模型隐藏.md)。

GUI／模型事件可省略机器 ID 来订阅所有机器，也可像示例一样指定 ID。`event.controller` 只读；`customData` 返回客户端已同步数据的副本。事件可能每帧多次调用，回调宜只计算显示结果。计算、扣料、修改器等服务端工作仍放在服务器脚本。

具名模型在客户端脚本重载时清空并重新注册。资源刷新会重建动画缓存而保留当前模型注册。找不到具名模型或渲染资源出错时回退机器定义的模型；定义也无可用模型时保留普通控制器显示，日志会说明错误。

本示例已做语法、资源引用和生产逻辑检查，实际 GUI、贴图及动画效果待游戏验收。见 [客户端脚本指南](../../docs/进阶/客户端脚本指南.md)。
