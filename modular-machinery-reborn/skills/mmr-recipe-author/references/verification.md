# 验证与源码入口

## 检查与交付

在有 Python 3 的环境运行（用当前环境实际解释器替换 `python`）：

```text
python <技能目录>/scripts/validate_recipe.py <配方.json> [更多配方.json] --machine <机器.json>
```

`--machine` 可省略，提供时仅核对机器 ID 关联。工具只读文件，检查常用字段、数值及已知误用；支持精确大整数。扩展需求和复杂选项会提示需人工复核。退出码 0 表示已覆盖的静态检查通过，1 表示发现问题，2 表示参数错误。它不加载 Forge 注册表、不执行 KubeJS，也不验证真实仓口或游戏运行。

有游戏验证条件时，先让在途加工结束，再 `/reload` 并检查第一条日志错误；`/mm-syntax` 诊断定义及关联，**不会应用修改**。靠近控制器执行 `/mm-diagnose` 并核对返回坐标，用 `/mm-hand` 查询手中物品/NBT（这些诊断命令需权限 2）。随后实际验证一批输入、输出、FE/t 和必要的逐 tick、并行行为。没有游戏条件时交付文件和验证步骤，明确记录尚未实机验证。

JSON 数据包根含 `pack.mcmeta` 和 `data/`，1.20.1 的 `pack_format` 为 15。机器目录是 `data/<namespace>/machinery/`，配方是 `data/<namespace>/recipes/`。配置机器放 `config/modular_machinery_reborn/machinery/`；机器来源优先级为 KubeJS > 配置 > 数据包。新增专属控制器方块需要两端预声明并重启，单纯 `/reload` 不会注册新方块。

## 当前源码核对入口

在项目根下按需读取，避免每次通读全部文档：

| 要核对的行为 | 文件（相对项目根） |
|---|---|
| 目录、重载、命令 | `docs/安装与重载.md` |
| 配方 JSON 与生命周期 | `docs/KJS-配方指南.md`；`src/main/java/com/reborn/modularmachinery/recipe/ModRecipeSerializers.java`、`MachineRecipe.java` |
| 需求字段与 NBT | 上述 `recipe/` 目录内的 `RequirementTypes.java`、`MachineRequirementParser.java`、`IngredientArrayParser.java`、`CatalystParser.java`、`NbtPredicate.java` |
| typed 方法 | `src/main/java/com/reborn/modularmachinery/kubejs/MachineRecipeJS.java` |
| 机器字段 | `src/main/java/com/reborn/modularmachinery/machine/MachineSchema.java` |
| 魔法、气体 | `docs/联动/魔法资源.md`；`magic/MagicRequirements.java`、`magic/MagicRequirement.java`、`compat/mekanism/MekanismModule.java`（后者位于同一 Java 包根） |
| 脚本回调与高级结构 | `docs/进阶/高级脚本指南.md`、`docs/进阶/进阶结构示例.md` |

旧注释可能记录历史限制；以当前解析器、注册逻辑和可复现行为判断支持情况。
