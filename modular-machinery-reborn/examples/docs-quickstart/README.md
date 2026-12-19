# 圆石加工机入门包

**MMCER 0.129.0 · Minecraft 1.20.1 · Forge · Java 17**　[搭建教程](../../docs/使用说明.md) · [配方指南](../../docs/KJS-配方指南.md) · [English](../../docs/en/Quickstart.md)

> **拆仓前先停料。** 等当前加工结束，取走成品，再拆仓室。从 0.128.3 起，这台机器加工中拆掉输出仓会暂停。保留控制器并装回原仓室即可继续，无需再投一份圆石。

## 安装时三选一

三套示例都定义机器 `tutorial:stone_processor` 和配方 `tutorial:stone`。首次练习推荐第一行。下载仓库源码后，在 `modular-machinery-reborn/examples/docs-quickstart/` 找到以下文件。

| 路线 | 从这里复制 | 安装到 | 额外准备 |
|---|---|---|---|
| **免供电** | [no-fe/](no-fe/) 整个文件夹 | `<世界>/datapacks/no-fe/` | 无 |
| 供电 JSON | [datapack/](datapack/) 整个文件夹，改名为 `mm_quickstart` | `<世界>/datapacks/mm_quickstart/` | FE 电源 |
| 供电 KubeJS | [mm_quickstart.js](kubejs/mm_quickstart.js) | `<实例>/kubejs/server_scripts/mm_quickstart.js` | KubeJS 6 及其依赖、FE 电源 |

数据包的安装目录内应直接看到 `pack.mcmeta` 和 `data/`。不要把整个 `docs-quickstart/` 当成一个数据包。切换路线前让旧批次结束，将旧包或脚本移出加载目录，安装新版本后执行 `/reload`。

## 搭建并检查

1. 在有权限的测试世界里执行 `/reload`。数据包用户用 `/datapack list enabled` 确认启用。用 `/mm-get_blueprint tutorial:stone_processor` 取得蓝图，右键预览。诊断和蓝图命令需要权限等级 2。
2. 普通机械控制器朝北，西侧紧邻物品输入仓，东侧紧邻物品输出仓。供电版还要在控制器正下方加能源输入仓，接入至少 20 FE/t。仓口按方块 ID 匹配，练习可拿中型仓。
3. 放入 1 个圆石，输出仓留空，不给控制器红石信号。正常 20 TPS 下约 5 秒得到 1 个石头。供电版单份消耗 2000 FE。
4. 没有产物时靠近控制器执行 `/mm-diagnose`，先确认返回坐标，再按[排错表](../../docs/使用说明.md#八排错和升级)检查。

## 修改哪份文件

| 想改什么 | 免供电版 | 供电 JSON 版 |
|---|---|---|
| 方块位置、结构或并行 | [机器定义](no-fe/data/tutorial/machinery/stone_processor.json) | [机器定义](datapack/data/tutorial/machinery/stone_processor.json) |
| 原料、时间或产物 | [配方](no-fe/data/tutorial/recipes/stone.json) | [配方](datapack/data/tutorial/recipes/stone.json) |

- **练习字符图**　用[字符版](pattern/stone_processor.json)替换供电数据包里的 `data/tutorial/machinery/stone_processor.json`。这份文件包含能源仓。改完执行 `/reload`，再用 `/mm-syntax` 和蓝图核对。[字符与方向](../../docs/使用说明.md#字符结构写法)
- **加专属控制器**　把[声明文件](claims/stone_processor.json)另放到两端的 `config/modular_machinery_reborn/machinery/`，重启两端。保留原来的完整结构和配方。
- **做可变长度的机器**　下一步看[进阶教学包](../docs-advanced/README.md)。给不同数据包使用不同目录名，避免两个名为 `datapack` 的文件夹混在一起。
