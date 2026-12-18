---
name: mmr-recipe-author
description: 为 Minecraft 1.20.1 / Forge 的 Modular Machinery Reborn 新增、修改或诊断机器配方时使用，支持 JSON 数据包与 KubeJS 6。普通工作台配方及同名模组不适用。
disable-model-invocation: true
---

# MMR 机器配方

依据目标工程的版本、注册信息与解析器判断。当前对照 MMCER 0.128.2（Java 17），旧示例的版本说明仅作历史参考。通信协议号不属于配方字段。用户当前指令优先于本技能的默认交付方式。

## 结构、锁定与新资源

- `parts` 和 `pattern` + `mapping` 选一种。按控制器朝北检查仓口方向，参考[字符图](../../docs/使用说明.md#字符结构写法)。多配方排错先确认控制器是否锁定了另一条配方。
- [环境传感器](../../docs/KJS-配方指南.md#环境传感器)需要结构内的传感器，需求写 `environment`、`io-type: input` 和 `subType`。按传感器位置验证，检查端口标签。
- [闪电](../../docs/KJS-配方指南.md#闪电科技)需要 AE2 和 ae2lt。`lightning` 使用 `tier`、正 long 整数 `amount` 和可选 `perTick`。档位为 `high_voltage` 或 `extreme_high_voltage`，KubeJS 使用 `.lightningInput(tier, amount)` 或 `.lightningOutput(tier, amount)`。大整数优先用 JSON。

## 按任务查阅

- JSON 配方的字段和数值范围见[配方格式](references/recipe-schema.md)。
- KubeJS 脚本、机器事件或 typed 方法见[KubeJS](references/kubejs.md)。
- NBT、备选输入、催化剂、延迟和修改器见[进阶需求](references/advanced.md)。
- 气体或魔法资源及依赖见[可选资源](references/optional-resources.md)。
- 选择模板、创建机器或核对 ID、仓口、计量单位及并行行为时看[编写约束](references/authoring.md)。
- 生成 JSON 或需要验证、重载、核对版本差异时看[验证与源码入口](references/verification.md)。

沿用工程命名空间与文件组织，核对机器 ID、资源及端口。提供可保存文件、目标路径和依赖，标明片段。对生成的 JSON 运行静态检查，分开说明静态检查、运行验证和未验证内容。
