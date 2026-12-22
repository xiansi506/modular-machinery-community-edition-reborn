# 圆石加工机示例文件

[第一课 创建机械](../../docs/使用说明.md#第一课-创建机械) · [第二课 创建配方](../../docs/使用说明.md#第二课-创建配方) · [返回示例目录](../README.md)

前两课的完整代码已经写在教程里。想直接复制文件时，只取下表中的两个 JSON，放到游戏实例的 `config/modular_machinery_reborn/` 下。

| 文件 | 放到哪里 | 用途 |
|---|---|---|
| [stone_processor.json](no-fe/data/tutorial/machinery/stone_processor.json) | `machinery/stone_processor.json` | 控制器朝北，西侧输入，东侧输出 |
| [stone.json](no-fe/data/tutorial/recipes/stone.json) | `recipes/stone.json` | 1 圆石加工 100 刻得到 1 石头 |

执行 `/reload` 后，用 `/mm-get_blueprint tutorial:stone_processor` 查看结构。沿用教程时，配方 ID 为 `modular_machinery_reborn:stone`。

## 改造同一台机器

- [接入 FE](../../docs/使用说明.md#选学-给机器接电)　给结构和配方各加一项。对照[结构](datapack/data/tutorial/machinery/stone_processor.json)和[配方](datapack/data/tutorial/recipes/stone.json)查看改完的文件。
- [改用字符图](pattern/stone_processor.json)　用这个文件替换已接电的机器定义。字母 `E` 代表能源输入仓。
- [改用 KubeJS](kubejs/mm_quickstart.js)　脚本包含机器和耗电配方，放入 `kubejs/server_scripts/`。切换前先将原有的同名定义备份到加载目录外。
- [注册专属控制器](../../docs/使用说明.md#专属控制器)　先看注册步骤，再参考[声明文件](claims/stone_processor.json)。

仅在一个世界使用时，也可以按[数据包目录说明](../../docs/安装与重载.md)组织文件。放在 `data/tutorial/recipes/stone.json` 时，配方 ID 是 `tutorial:stone`。同一台机器只保留一套定义。
