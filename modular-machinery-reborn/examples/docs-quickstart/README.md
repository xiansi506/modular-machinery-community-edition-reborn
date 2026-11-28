# 圆石加工机入门示例

适用于 **MMCER 0.125.0 / Minecraft 1.20.1 / Forge / Java 17**。两种结构写法已离线核对，游戏内搭建待验收。[使用说明](../../docs/使用说明.md) · [配方指南](../../docs/KJS-配方指南.md)

## 安装：二选一

1. **数据包**：把整个 `datapack` 文件夹复制到 `<世界>/datapacks/`，可重命名为 `mm_quickstart`；确保 `pack.mcmeta` 直接位于这个文件夹内。执行 `/reload`。
2. **KubeJS**：安装 KubeJS 及其依赖，把 `kubejs/mm_quickstart.js` 复制到 `<实例>/kubejs/server_scripts/`，执行 `/reload`。不要同时安装上面的等价数据包。

两种方式都注册机器 `tutorial:stone_processor` 和配方 `tutorial:stone`。通用控制器朝北，西边物品输入仓、东边物品输出仓、下方能源输入仓；给输入仓圆石，给能源仓供 FE，输出留空。单并行每 100 tick 消耗 1 圆石和 2000 FE，产出 1 石头。

结构文件使用仓口的**方块 ID**，接受该家族任意等级；创造栏里的等级物品名称／ID可能不同。取得蓝图可用 `/mm-get_blueprint tutorial:stone_processor`。

## 在数据包中试用字符结构

用[字符版机器定义](pattern/stone_processor.json)替换已安装数据包内的 `data/tutorial/machinery/stone_processor.json`，然后执行 `/mm-syntax` 检查格式和 `/reload` 应用修改。两份机器文件代表同一个 `tutorial:stone_processor`。替换后按原示例连接仓口、供电和加工。[字符与方向说明](../../docs/使用说明.md#字符结构写法)

## 专属控制器和进阶

需要专属控制器时，另外把 `claims/stone_processor.json` 复制到 `config/modular_machinery_reborn/machinery/`，在两端重启。该文件只声明控制器，不代替数据包或脚本的完整结构。

扩展时保持基础例子可运行，再加并行、催化剂和适配器；具体字段及限制见配套指南。

需要动态段、选择标签和预览 NBT 时，继续使用 [进阶教学包](../docs-advanced/README.md)。安装位置和重载边界见 [安装与重载](../../docs/安装与重载.md)。
