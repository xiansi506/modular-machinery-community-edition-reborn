# 不朽花冠聚合机 · 搭建与使用说明

> **旧整合包搭建案例**　公开目录只含说明。下文假定已经安装原整合包的机器配置、配方和相关模组。单独复制本页无法注册机器。需要可安装示例时，选[圆石加工机](../docs-quickstart/README.md)或[综合示例包](../../example-datapack/README.md)。

该整合包用这台机器制作不朽花冠（`rainbow_lotus:immortal_bloom_crown`），并有 25% 概率产出副产物永恒花瓣（`rainbow_lotus:eternal_petal`）。

## 一、首次注册专属控制器

本案例把完整机器定义放在配置目录。也可用[控制器声明](../../docs/使用说明.md#专属控制器)配合数据包结构。

```
config/modular_machinery_reborn/machinery/immortal_bloom_assembler.json
```

新增方块只在启动时注册。联机时先确保客户端和服务端有相同配置。

- **重启游戏** → 创造栏出现 **不朽花冠聚合机控制器**（`immortal_bloom_assembler_controller`），
  它只认这一台机器，搭别的机器结构不会成型。
- 配方放在 `config/modular_machinery_reborn/recipes/` 里，改它 `/reload` 即可，**不用重启**。

> 启动后如果没看到控制器，去 `logs/latest.log` 里搜 `modular_machinery_reborn`，
> 加载器会说明扫描到了什么。

---

## 二、结构（38 格 + 控制器）

一座 **5×5 祭坛**：底座一层，四角三格石柱，正上方悬浮一颗盖亚水晶。

```
y = 2   石柱顶层         ■ · · · ■
                        · · · · ·
                        · · · · ·
                        · · · · ·
                        ■ · · · ■

y = 1   石柱二层 + 焦点   ■ · · · ■       ◆ = 盖亚水晶（正中央 0,1,0）
                        · · · · ·
                        · · ◆ · ·
                        · · · · ·
                        ■ · · · ■

y = 0   石柱一层         ■ · · · ■       C = 控制器（正中央 0,0,0）
                        · · · · ·
                        · · C · ·
                        · · · · ·
                        ■ · · · ■

y = -1  底座 5×5         ■ ■ ■ ■ ■       25 格，每格都可放仓口
                        ■ ■ ■ ■ ■
                        ■ ■ ■ ■ ■
                        ■ ■ ■ ■ ■
                        ■ ■ ■ ■ ■
```

`■` = 石柱 · `◆` = 盖亚水晶 · `C` = 控制器 · `·` = 空格

### 材料清单

| 层 | 方块 | 数量 | 中文名 |
|---|---|---|---|
| y = -1 | `modular_machinery_reborn:blockcasing` **或任意仓口** | 25 | 机械外壳 / 各种仓口 |
| y = 0 四角 | `botania:manasteel_block` | 4 | 魔力钢块 |
| y = 1 四角 | `botania:manasteel_block` | 4 | 魔力钢块 |
| y = 1 中央 | `botania:gaia_pylon` | 1 | 盖亚水晶 |
| y = 2 四角 | `botania:elementium_block` | 4 | 源质钢块 |

- 魔力钢块 ×8 = 72 个魔力钢锭（1 铁锭 + 魔力）
- 源质钢块 ×4 = 36 个源质钢锭
- 盖亚水晶 = 1 魔法水晶 + 4 精灵尘 + 4 源质钢锭（可合成）

### 仓口怎么放

**底座 25 格任意位置都能放仓口**，想放哪放哪。这台机器需要：

| 仓口 | 最低等级 | 中文名 | 原因 |
|---|---|---|---|
| 物品输入仓 | 强化（9 槽） | 强化物品输入仓 | 要同时放入 **7 种**材料 |
| 物品输出仓 | 任意等级 | —— | 只需放 1~2 格产物 |
| 能源输入仓 | **大型（8192 FE/t）** | 大型能源输入仓 | 配方需要 8192 FE/t |
| 流体输入仓 | 中型（1000 mB） | 中型流体输入仓 | 配方需要 1000 mB 水 |

> 也可以放**多个**低等级仓口——机器会把所有同类输入仓的容量加起来用。

---

## 三、配方

| 项目 | 值 |
|---|---|
| 时长 | 1200 tick（60 秒） |
| 能源 | 8192 FE/t（合计 9,830,400 FE） |
| 流体 | 1000 mB 水（**开工时一次性抽取**） |

**输入**（开工时一次性扣除，共 7 种）：

| 物品 | 数量 | 中文名 | 获取途径 |
|---|---|---|---|
| `rainbow_lotus:irisotos` | 1 | 彩虹莲 | 花瓣药台：12 色花瓣 + 精灵尘 |
| `botania:terrasteel_ingot` | 8 | 泰拉钢锭 | 泰拉凝聚板 |
| `botania:gaia_ingot` | 4 | 盖亚魂锭 | 4 泰拉钢锭 + 4 盖亚之魂 合成 |
| `botania:life_essence` | 4 | 盖亚之魂 | 盖亚守卫掉落 |
| `botania:mana_diamond` | 8 | 魔力钻石 | 魔力池 + 钻石 |
| `avaritia:crystal_matrix_ingot` | 1 | 水晶矩阵锭 | 无尽贪婪 |
| `minecraft:nether_star` | 1 | 下界之星 | 凋灵 |

**产出**：

| 物品 | 数量 | 概率 | 中文名 |
|---|---|---|---|
| `rainbow_lotus:immortal_bloom_crown` | 1 | 100% | 不朽花冠 |
| `rainbow_lotus:eternal_petal` | 1 | **25%** | 永恒花瓣 |

> 概率是**每条产物独立掷骰**，25% 不影响花冠本体必定产出。

---

## 四、几个要知道的机制

1. **输入在开工时扣除**，不是完工时。放料进去立刻消失是正常的。
2. **能源按 8192 FE/t 每 tick 扣除**，可以在能源仓上看到储量下降。
3. **完工前按「必定产出」检查输出仓空间**；放不下就保持进度，且**不消耗当 tick 的能源**。
4. **结构被破坏会丢弃已支付的输入**（等同旧版 `failure-action: reset`）。搭之前先确认仓口够用。
5. 定义和配方里都写了 `_comment` 字段——**纯注释，加载器会忽略**，留着方便你改数值。

---

## 五、文件位置

| 文件 | 位置 |
|---|---|
| 机器定义 | `config/modular_machinery_reborn/machinery/immortal_bloom_assembler.json` |
| 配方 | `config/modular_machinery_reborn/recipes/immortal_bloom_crown.json` |
| 本说明 | `config/modular_machinery_reborn/README-不朽花冠聚合机.md` |

- 只改结构数据可用 `/reload`。新增专属控制器方块需要客户端与服务端一起重启，见[重载说明](../../docs/安装与重载.md)。
- 改**配方**（材料、时长、概率）→ 只需 `/reload`
