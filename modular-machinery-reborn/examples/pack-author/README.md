# 整合包作者示例

[示例目录](../README.md) · [文件位置](../../docs/安装与重载.md) · [配方指南](../../docs/KJS-配方指南.md)

本页用同一台机器演示三件事。先让结构成型，再为配方补上仓口，最后选择是否注册专属控制器。只想先跑通一条配方，直接装[圆石加工机](../docs-quickstart/README.md)。

## 先选分发方式

| 需求 | 完整结构放哪里 | 配方放哪里 | 专属方块怎么来 |
|---|---|---|---|
| 仅在测试世界试做 | 世界数据包 | 同一个数据包 | 先用通用机械控制器 |
| 数据包定义机器，想要专属控制器 | 世界数据包 | 同一个数据包 | 两端配置目录加[简短声明](claim-example.json)，重启 |
| 整合包内每个世界都使用 | 实例的 `config/modular_machinery_reborn/machinery/` | 实例的 `config/modular_machinery_reborn/recipes/` | 两端放完整机器定义，启动时扫描 |

**不要同时复制三套。** 配置目录中的完整机器定义会覆盖数据包同 ID 的结构。只声明控制器时，省略 `parts`、`pattern` 和 `mapping`。

## 第一步：看清三个 ID

将[本页数据包](datapack/)复制为 `<世界>/datapacks/author_demo/`，确认 `pack.mcmeta` 就在这个目录。执行 `/reload`。下面是这份数据包的真实路径。

| 文件或字段 | 游戏中对应的 ID |
|---|---|
| [机器文件](datapack/data/example_pack/machinery/example_machine.json)写 `"registryname": "example_machine"` | 省略命名空间，机器是 `modular_machinery_reborn:example_machine` |
| [配方文件](datapack/data/example_pack/recipes/example_machine_demo.json)写 `"machine": "example_machine"` | 指向上面这台机器，配方自己的 ID 是 `example_pack:example_machine_demo` |
| [控制器声明](claim-example.json)也写 `"registryname": "example_machine"` | 重启注册后得到 `modular_machinery_reborn:example_machine_controller` |

用 `/mm-get_blueprint modular_machinery_reborn:example_machine` 查看布局。控制器脚下 `y=-1` 是**完整的 3×3 机箱底座**，正中间也需要机箱。控制器位于上一层中心 `(0,0,0)`。

## 第二步：让示例真正出料

原文件用底座演示结构匹配，只有机箱时无法给附带的配方供料。要测试加工，把本地机器文件的 **`parts` 数组值**整体换成下面的数组。保留其余字段，包括上方通风口的可选修改器。

```json
[
  { "x": [-1, 0, 1], "y": -1, "z": [-1, 0, 1], "elements": "modular_machinery_reborn:blockcasing" },
  { "x": -1, "y": 0, "z": 0, "elements": "modular_machinery_reborn:item_input_hatch" },
  { "x":  1, "y": 0, "z": 0, "elements": "modular_machinery_reborn:item_output_hatch" },
  { "x":  0, "y": 0, "z": 1, "elements": "modular_machinery_reborn:energy_input_hatch" }
]
```

1. `/reload` 后用蓝图复查。在底座上方让控制器朝北，西侧放物品输入仓、东侧放物品输出仓、南侧放能源输入仓。
2. 保持控制器上方空着，给能源仓供电，输入仓只放 1 圆石。单份配方运行 40 tick，消耗 10 FE/t，共 400 FE，产出 1 石头。
3. 完成一批后，在控制器正上方 `(0,1,0)` 放 `blockcasing[casing=vent]`，再试 1 圆石。该位置的 `modifier` 让物品输出翻倍。取下它，改为投入 4 个圆石，再观察内置并行 4 的效果。并行仍受能源和输出空间约束。

## 第三步：选择是否注册专属控制器

- **保留数据包**　只复制 [claim-example.json](claim-example.json) 到两端的 `config/modular_machinery_reborn/machinery/`，然后重启。以后只改结构和配方可执行 `/reload`。
- **改用配置分发**　把已补好仓口的完整 `example_machine.json` 和 `example_machine_demo.json` 分别放进上表的配置目录。移出原数据包和重复的声明后重启两端。配置配方 ID 将变成 `modular_machinery_reborn:example_machine_demo`，同步检查脚本引用和配方锁定。

方块注册只在启动时进行。控制器已出现但结构无法识别时，核对完整机器定义是否也加载成功。只有声明时没有可匹配的结构。

## 升级总线

给第二步的 `parts` 数组再加一项，放在控制器北侧。下方是**单个部件**，和前一个数组元素之间需要逗号。

```json
{ "x": 0, "y": 0, "z": -1, "elements": "modular_machinery_reborn:upgrade_bus" }
```

从综合示例取[加速升级](../../example-datapack/data/modular_machinery_reborn/upgrade/example_speed.json)和[扳手映射](../../example-datapack/data/modular_machinery_reborn/upgrade/wrench.item.json)，把两个文件放入同一个 `config/modular_machinery_reborn/upgrade/` 目录。已有这组定义时不要重复安装。

重载后按新增位置装上升级总线。先试空总线，再放入一把扳手。没有其他修饰时，新批次的基础时长从 40 tick 缩短为 20 tick。升级要有类型、有效载体和兼容机器，单把扳手放在背包里不会生效。[升级字段和叠加](../../example-datapack/README.md#升级声明)

## 工厂与并行

| 目标 | 调整位置 | 验证方式 |
|---|---|---|
| 同一个配方一次做多份 | 机器 `parallelizable`、`internal-parallelism`、`max-parallelism` 和配方上限 | 比较同一批次的投料与产物 |
| 多条加工进度同时运行 | 完整机器定义写 `has-factory`、`max-threads`，使用工厂控制器 | 观察各线程的进度，确认不同配方各自的输入输出 |
| 只允许工厂控制器 | 核对 `has-factory` 和 `factory-only`，专属方块声明也要一致 | 重启两端后检查可用控制器 |

[claim-factory-example.json](claim-factory-example.json) 指向另一台机器 `example_factory`，与本页的 `example_machine` 不同。它需要[配套工厂定义](../../example-datapack/data/modular_machinery_reborn/machinery/example_factory.json)。请按[综合示例](../../example-datapack/README.md)安装完整数据包，两个相同的工厂声明选一个。核心线程白名单填写实际配方资源 ID。

[回到安装与重载](../../docs/安装与重载.md) · [工厂脚本](../../docs/进阶/高级脚本指南.md#控制器与工厂运行时) · [开发教程](../../docs/README.md)
