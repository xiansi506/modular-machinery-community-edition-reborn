# 综合示例数据包

[示例目录](../examples/README.md) · [整合包作者示例](../examples/pack-author/README.md) · [配方指南](../docs/KJS-配方指南.md)

本包包含四台机器、十二条配方和升级示例。第一次使用 MMCER，建议先试[三个方块的免供电机器](../examples/docs-quickstart/README.md)。

## 安装

把 [pack.mcmeta](pack.mcmeta) 和整个 [data/](data/) 放进 `<世界>/datapacks/default-machines/`。进入对应世界后执行 `/reload`，检查 `/datapack list enabled` 和 `/mm-syntax`。仅用通用控制器时无需复制 `claims/`。

| 机器定义 | 先看哪条配方 | 练习目标 |
|---|---|---|
| [合金炉](data/modular_machinery_reborn/machinery/alloy_furnace.json) | [圆石加工](data/modular_machinery_reborn/recipes/alloy_smelter/alloy_smelter_parallel_demo.json) | 升级总线、并行控制器与通风口增产 |
| [离心机](data/modular_machinery_reborn/machinery/iron_centrifuge.json) | [岩浆膏](data/modular_machinery_reborn/recipes/centrifuge/centrifuge_centrifuge_magma_cream.json) | 对照[机箱变量](data/modular_machinery_reborn/machinery/casings.var.json)选仓口，验证多种产物 |
| [变压器](data/modular_machinery_reborn/machinery/power_transformer.json) | [能量转换](data/modular_machinery_reborn/recipes/power_transformer_energy_transform.json) | [按层搭建](../docs/进阶/结构图-power_transformer.md)，观察输入和输出各 128 FE/t |
| [工厂示范机](data/modular_machinery_reborn/machinery/example_factory.json) | [圆石](data/modular_machinery_reborn/recipes/example_factory/example_factory_stone.json)和[煤](data/modular_machinery_reborn/recipes/example_factory/example_factory_smelt.json) | 看两条不同配方同时推进 |

执行 `/mm-get_blueprint modular_machinery_reborn:alloy_furnace` 查看合金炉。其他机器把冒号后面改为 `iron_centrifuge`、`transformer` 或 `example_factory`。变压器用 `registryname` 的值，不用文件名。

配方根 `type` 写 `modular_machinery_reborn:machine`。这里部分旧需求保留兼容别名；新配方可以写 `item`、`energy` 等短名。[完整 JSON 与 KubeJS 对照](../docs/KJS-配方指南.md#一选一种配方入口)

## 怎么让这些机器拥有专属控制器

将要用的[声明文件](claims/)复制到客户端和服务端的 `config/modular_machinery_reborn/machinery/`，保留本数据包并完整重启。声明在启动时注册方块，结构由数据包提供。只改结构或普通配方时可用 `/reload`。

| 声明文件 | 得到 | 绑定 |
|---|---|---|
| `claims/alloy_furnace.json` | `alloy_furnace_controller` | `modular_machinery_reborn:alloy_furnace` |
| `claims/iron_centrifuge.json` | `iron_centrifuge_controller` | `modular_machinery_reborn:iron_centrifuge` |
| `claims/transformer.json` | `transformer_controller` | `modular_machinery_reborn:transformer` |
| `claims/example_factory.json` | `example_factory_controller` **与** `example_factory_factory_controller` | `modular_machinery_reborn:example_factory` |

如果还需要独立的工厂控制器，声明和完整定义都要启用 `has-factory`。只在数据包中写这个字段，无法临时注册新方块。详见[专属控制器](../docs/使用说明.md#专属控制器)。

## 升级声明

升级由两类 JSON 组成。放在数据包 `data/<namespace>/upgrade/` 或 `config/modular_machinery_reborn/upgrade/`，修改后执行 `/reload`。

| 文件 | 用途 |
|---|---|
| [example_speed.json](data/modular_machinery_reborn/upgrade/example_speed.json) | 可叠加，最多 4 层，每层时长乘 0.5 |
| [wrench.item.json](data/modular_machinery_reborn/upgrade/wrench.item.json) | 将扳手映射到加速升级 |
| [example_output_doubler.json](data/modular_machinery_reborn/upgrade/example_output_doubler.json) | 只兼容合金炉，物品产量乘 2 |
| [modularium.item.json](data/modular_machinery_reborn/upgrade/modularium.item.json) | 将模块化合金锭映射到产量升级 |
| [example_charge.json](data/modular_machinery_reborn/upgrade/example_charge.json) | 动态类型示例，本包没有为它配置载体 |

先看类型文件的 `name`，再确认 `*.item.json` 的 `upgrade` 指向它。`item` 需要已注册的物品 ID。用 `compatible-machines` 限定白名单，`incompatible-machines` 排除指定机器。`max-stack` 和 `stackable` 决定可装数量与叠加方式。更多用法见[升级回调](../docs/进阶/高级脚本指南.md#升级定义与升级回调)。

## 升级总线

合金炉控制器正上方 `(0,1,0)` 可用升级总线替代燃烧室机箱。拿 1 个圆石测试，供电并保持输出有空间。把升级物品放进总线，下一个新批次生效。这里也能用通风口测试双倍产出，通风口与总线占同一个位置。

| 装配 | 按 `alloy_smelter_parallel_demo` 开工一次 |
|---|---|
| 空总线 | 1 圆石 → 1 石头，耗时 **5 tick** |
| 总线里 1 个扳手（`example_speed`） | 1 圆石 → 1 石头，耗时 **3 tick** |
| 总线里 2 个扳手（`stackable`） | 耗时 **1 tick**（5 × 0.25 = 1.25 → 1） |
| 总线里 1 个模块化合金锭（`example_output_doubler`） | 1 圆石 → **2 石头**，耗时 5 tick |

## 并行控制器

合金炉上层中心 `(0,1,1)` 可用并行控制器替代普通机箱。先清空升级总线，输入只放圆石，给输出仓留足空间。用控制器锁定这条配方，可以排除其他原料干扰。

- 本例内置并行 1。额外提供 4 份额度时，一批最多加工 5 个圆石。资源不足时实际份数会降低或需要等待。
- 基础配方单份 100 FE/t，持续 5 tick。5 份同时运行需要 500 FE/t，总计 2500 FE，输出 5 石头。
- 若使用最大贡献 512 的终极并行控制器，理论上限为 513 份，需要 51,300 FE/t、256,500 FE 和至少 9 个空物品槽来放石头。实际以仓口、供电和配置为准。

## 工厂控制器

并行提高单批份数，工厂为多条加工分别维护进度。两者可以组合，线程仍共享结构仓口。[工厂和配方锁定](../docs/使用说明.md#六并行工厂与配方锁定) · [Jade 合计能量](../docs/联动/工厂能量信息.md)

### 示范机：`example_factory`

用通用工厂控制器，或用 [example_factory.json 声明](claims/example_factory.json)注册专属工厂控制器。机器设置了 4 个普通线程名额和一个名为 `smelter` 的核心线程。核心线程的 `recipes` 为空时，不额外限制配方。

1. 按蓝图搭铁块底座、金块顶层和中间层。控制器朝北时，物品输入仓在 `(1,0,1)`，输出仓在 `(-1,0,1)`，能源输入仓在 `(0,0,2)`，中心 `(0,0,1)` 是岩浆。
2. 保持自动选择，给能源仓供电。分别测试圆石和煤。圆石配方 5 tick 产出石头，煤配方 10 tick 产出钻石并消耗 100 FE/t。
3. 同时准备两种材料，观察各自进度和两个产物。如果只有一条配方运行，检查是否已锁定配方、是否使用工厂控制器以及输出空间和供电是否足够。

[返回教程目录](../docs/README.md)
