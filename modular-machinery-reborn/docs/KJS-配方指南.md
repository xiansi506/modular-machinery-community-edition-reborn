# 配方指南：JSON、KubeJS 与高级加工

[教程目录](README.md) · [搭第一台机器](使用说明.md) · [文件放哪里](安装与重载.md#文件应该放哪里) · [可视化配方编辑器](可视化配方编辑器.md)

适用 **MMCER 0.128.1 / Minecraft 1.20.1 / Forge / KubeJS 6（可选）**。

上一篇我们把机器搭了起来，这一篇正式来给它写“工艺单”——配方。如果说机器 JSON 决定的是“长什么样”，那配方就决定了它“吃什么、耗多少电、跑多久、最后吐出什么”。

下面这页内容以[供电版圆石加工机](../examples/docs-quickstart/README.md)为例；如果你手头还在用免供电版，先不用拆机器，把例子里的 `energy` 需求那一行跳过就行。想要加上电时，再照着[供电版搭建说明](使用说明.md#二最小练习圆石加工机)在控制器正下方补一个能源输入仓。

---

## 按问题查字段

| 我想做什么 | 直接点这里 |
|---|---|
| 从零写一条完整配方 | [完整 JSON](#完整-json) · [KubeJS raw 写法](#kubejs-raw-写法) · [KubeJS typed 写法](#kubejs-typed-写法) |
| 调耗时、耗电、扣料/失败处理 | [根字段和结算时机](#二根字段和结算时机) · [能源](#能源) · [延迟扣料](#延迟扣料不会被缩短时长跳过) |
| 填各类输入输出需求 | [物品](#物品与标签) · [流体](#流体与逐-tick-流体) · [气体](#mekanism-气体) · [闪电](#闪电科技) · [环境](#环境传感器) · [魔法](联动/魔法资源.md) · [气动与余烬](联动/气动工艺与余烬.md) |
| 多选一原料、催化剂、NBT、指定仓口 | [备选输入组](#备选输入组消费其中一项) · [催化剂](#催化剂可选材料与本次增益) · [NBT 条件](#nbt-条件) · [指定端口](#只访问指定端口) |
| 算加成倍率、控并行、按模式切换配方 | [修改器的字段](#修改器的字段) · [并行参数](#并行参数怎样配合) · [数值接口](#数值接口) |
| 查 KubeJS 方法表或偷懒搬运原版配方 | [KubeJS 方法速查](#六kubejs-方法速查和机器字段) · [熔炉导入](#熔炉导入声明) · [复用其他机器](#复用另一台机器的配方) · [命令与事件](#八命令与机器事件) |
| 改完加载报错或机器死活不转 | [常见错误与验收清单](#九常见错误与验收清单) · [排错五步法](安装与重载.md#建议的排错顺序) |

> **动手前先看清结构层级**：整份配方外面套着 `type`、`machine` 和 `requirements`；像 `io-type`、`amount` 这些需求字段要放进 `requirements` 数组里；而 `parts`、`mapping`、`smart-interfaces` 属于**机器结构文件**，别写错文件！另外再次提醒：标准 **JSON 文件里不能带注释**。

---

## 一、选一种配方入口

写配方有三条路，**效果完全等价，挑你最顺手的一种用就行**：

| 写法 | 文件放哪里 | 适合谁 |
|---|---|---|
| **JSON 数据包** | `data/<namespace>/recipes/<path>.json` | 不想装 KubeJS、结构清晰的整合包/数据包（必须写根 `type`） |
| **KubeJS raw 写法** | `kubejs/server_scripts/*.js` 的 `ServerEvents.recipes` | 习惯 JS 里直接传对象、需要用循环批量写配方 |
| **KubeJS typed 写法** | 同上 | 喜欢 `.itemInput(...).energyInput(...)` 链式调用的魔改作者 |

改完保存（UTF-8），回游戏敲 `/reload`，先瞄一眼聊天栏 KubeJS 报错和 `logs/latest.log`，再去 JEI 或控制器里看结果。注意：**同 ID 的等价配方只装一种**，别一边放数据包一边放脚本，自己覆盖自己。

### 完整 JSON

保存为 `data/tutorial/recipes/stone.json`，它的实际配方 ID 就是 `tutorial:stone`：

```json
{
  "type": "modular_machinery_reborn:machine",
  "machine": "tutorial:stone_processor",
  "registryName": "stone",
  "recipeTime": 100,
  "max-parallelism": 64,
  "requirements": [
    { "type": "item", "io-type": "input", "item": "minecraft:cobblestone", "amount": 1 },
    { "type": "energy", "io-type": "input", "energyPerTick": 20 },
    { "type": "item", "io-type": "output", "item": "minecraft:stone", "amount": 1 }
  ]
}
```

### KubeJS raw 写法

把下面这段放进 `kubejs/server_scripts/stone.js`。如果你之前已经用数据包建好了机器，只要把原来的配方文件移走，机器文件可以照样留着：

```js
ServerEvents.recipes(event => {
  event.custom({
    type: 'modular_machinery_reborn:machine',
    machine: 'tutorial:stone_processor',
    registryName: 'stone',
    recipeTime: 100,
    'max-parallelism': 64,
    requirements: [
      { type: 'item', 'io-type': 'input', item: 'minecraft:cobblestone', amount: 1 },
      { type: 'energy', 'io-type': 'input', energyPerTick: 20 },
      { type: 'item', 'io-type': 'output', item: 'minecraft:stone', amount: 1 }
    ]
  }).id('tutorial:stone')
})
```

### KubeJS typed 写法

链式调用写起来最清爽，也方便你在 JS 里套 `for` 循环批量生配方。注意单独用下面这段时，游戏里得先有 `tutorial:stone_processor` 这台机器；想看“机器+配方”写在一起的完整文件，直接抄[完整入门脚本](../examples/docs-quickstart/kubejs/mm_quickstart.js)：

```js
ServerEvents.recipes(event => {
  event.recipes.modular_machinery_reborn.machine('tutorial:stone_processor')
    .registryName('stone')
    .time(100)
    .parallelism(64)
    .itemInput('minecraft:cobblestone', 1)
    .energyInput(20)
    .itemOutput('minecraft:stone', 1)
    .id('tutorial:stone')
})
```

这里再提醒一次：**`.id(...)` 才决定配方的真实资源 ID**，`.registryName(...)` 只是配方名称字段；写配方的时候可别把机器那边的全小写 `registryname` 误写成配方的字段了。

### 用第二条配方验证自己改对了

别光把圆石配方抄一遍就结束了，亲手加第二条配方（**1 沙子 → 1 玻璃**）最能检验自己是不是真的掌握了！保留现有的圆石配方，数据包用户把 `stone.json` 复制成同目录下的 `sand.json`，KubeJS 用户则在同一个 `ServerEvents.recipes` 里再加一条链，改动下面这几处：

| 要改哪里 | JSON 版怎么改 | KubeJS typed 版怎么改 |
|---|---|---|
| 新配方 ID | 改文件名为 `sand.json`（ID 变成 `tutorial:sand`） | `.id('tutorial:sand')` |
| 配方名 | `"registryName": "sand"` | `.registryName('sand')` |
| 输入 | `item` 改为 `"minecraft:sand"` | `.itemInput('minecraft:sand', 1)` |
| 输出 | `item` 改为 `"minecraft:glass"` | `.itemOutput('minecraft:glass', 1)` |
| 时长 | `"recipeTime": 40` | `.time(40)` |

`machine` 依然指着 `tutorial:stone_processor`（免供电版不写能源，供电版保持 20 FE/t）。保存后敲 `/reload`，确保控制器没锁死在旧配方上（切回[自动选择配方](使用说明.md#选定下一批要加工的配方)），往输入仓放 1 个沙子：2 秒（40 tick）后你就能拿到 1 块玻璃（供电版耗电 800 FE），同时再放圆石照样能出石头。要是发现圆石没反应或者只认玻璃，八成是两条配方用了同一个 ID 互相覆盖了！

---

## 二、根字段和结算时机

下面这些字段写在整份配方 JSON 的最外层（根对象里）：

| 根字段 | 它是干嘛的 |
|---|---|
| `type` | **必填**，固定写 `"modular_machinery_reborn:machine"`（typed 脚本会自动帮你补上） |
| `machine` | 这条配方给哪台机器用，写完整机器 ID；写成数组 `["a", "b"]` 表示多台机器共享这条配方 |
| `registryName` | 可选名称，省略时默认取配方资源路径 |
| `recipeTime` | 基础加工时长，单位 tick（20 tick = 1 秒），至少为 `1`，默认 `100` |
| `requirements` | 非空数组，里面放具体的输入/输出/条件需求（只有配方适配器声明例外） |
| `max-parallelism` | 限制这条配方最多开几并行；写正整数生效，写 `0` 或省略则听机器自己的上限（想强迫只跑 1 份就写 `1`） |
| `priority` | 优先级整数，默认 `0`；**数字越小越优先被尝试**（同层再按输入权重排） |
| `cancelIfPerTickFails` | 默认 `false`；设为 `true` 时，一旦逐 tick 阶段缺电/缺料，直接放弃这次合成（注意：开工时扣掉的一次性原料**不会退还**） |
| `tooltips` | 字符串数组，在 JEI 配方页面展示给玩家的作者说明 |
| `startCommands` / `processingCommands` / `finishCommands` | 在开工、加工中、完工三个阶段执行的服务端指令，详见[第八节](#八命令与机器事件) |
| `adapter` / `modifiers` | 专门给[配方适配器](#七配方适配器导入现成配方)导入配方用的，普通配方别往根对象里塞 `modifiers` |

一条配方从开始到结束，严格按三个阶段结算：

| 阶段 | 引擎在做什么 | 拿圆石配方（单份）举例 |
|---|---|---|
| **1. 开工** | 校验环境条件、一次性扣掉普通输入与选中的催化剂、锁定本批修改器与并行数 | 从输入仓扣走 `1` 个圆石 |
| **2. 加工中** | 每个成功推进的 tick 复检环境，并结算 `perTick` 资源（能源、逐 tick 流体/气体等） | 连续 `100` 个 tick，每 tick 扣 `20` FE |
| **3. 完工** | 结算所有输出项并按各自概率掷点，把成品塞进输出仓 | 往输出仓放进 `1` 个石头 |

如果加工中突然断电或断供逐 tick 流体，默认行为听机器的 `failure-action`：
- `still`：停在当前进度原地等待（电来了继续）；
- `reset`：进度直接归零（已经扣掉的开工原料不退）；
- `decrease`：进度每 tick 倒退 1。

如果打开了 `cancelIfPerTickFails: true`，缺电/缺料就直接取消本次合成。记住：**无论哪种失败策略，都不会因为“输出仓满了放不下”而反复重启再扣一遍原料**，它会在最后等待输出空间腾出来。

> **关于 1.12.2 旧配方的迁移**：需求里的 `"type"` 虽然可以简写成 `"item"`，也能兼容旧的 `"modularmachinery:item"` 命名空间，但这**不代表** 1.12.2 的整个 JSON 或 `.zs` 脚本能直接丢进来跑——旧版物品 ID、元数据（`@meta`）、气体名和 CrT API 都得按 1.20.1 的规则改写。

---

## 三、基础需求

下面的小代码块都是放进 `requirements: [ ... ]` 数组里的单条对象。再次提醒：**配方里多写了一种输入（比如突然加了一行流体），并不会让机器凭空多出一个流体仓**——一定记得去机器结构里也加上对应的仓口！

每条需求都必须有 `type` 和 `io-type`（`input` 或 `output`）。另外还能按需加上：
- `"selector-tag": "标签名"`：只从结构里贴了同名标签的端口读写；
- `"parallelize-unaffected": true`：哪怕开了 64 并行，这条需求也只算 1 份固定成本。

### 物品与标签

```json
{
  "type": "item",
  "io-type": "input",
  "item": "#forge:ingots/iron",
  "amount": 2,
  "chance": 1.0
}
```

- 前面加 `#` 表示**物品标签**（比如 `#forge:ingots/iron`）。以前 1.12.2 习惯写的 `ore:ingotIron` 对常见矿辞虽有兼容转换，但 1.20.1 新写配方强烈建议老老实实用标准标签；**输出千万别写标签**，写死一个具体物品 ID 才不会因为装了不同模组导致产出随机变样。
- 想做“随机掉落 1～3 个燧石，且只有 25% 概率触发”的**范围产出**，只在物品输出里这么写：

```json
{
  "type": "item",
  "io-type": "output",
  "item": "minecraft:flint",
  "minAmount": 1,
  "maxAmount": 3,
  "chance": 0.25
}
```

- 注意区分 **概率（`chance`）** 和 **随机数量（`minAmount` / `maxAmount`）**：先按 `chance` 决定这次有没有中奖，中奖了再在最小～最大之间随机一个数量（注意：输入数量必须固定，不能用 `minAmount`/`maxAmount` 做“随机多扣或少扣输入”）。
- **关于 `chance: 0` 的常见误解**：`chance` 是 `0～1` 的小数（默认 `1`）。如果把一条输入的 `chance` 设为 `0`，确实不会真的把它扣掉，**但在开工检查时，仓口里依然得真的有这个物品**（尤其催化剂一定要存在且能被选中）。另外，开了 N 并行时，概率是按这一整批需求一起掷点的，别指望 64 并行能帮你掷 64 次独立骰子。

### 流体与逐 tick 流体

```json
{
  "type": "fluid",
  "io-type": "input",
  "fluid": "minecraft:water",
  "amount": 1000,
  "perTick": false
}
```

- 单位是 **mB**（`1000 mB = 1 桶`）。
- 把 `"perTick"` 设为 `true` 就成了每个加工 tick 都消耗/产出这么多流体；输出只要把 `"io-type"` 改成 `"output"`。**注意本版不单独用 `fluid_pertick` 这个 type 名**，统一用 `fluid` + `perTick: true`。如果开了并行，供液速度要跟得上 **`mB/t × 并行数`**！

### 能源

```json
{
  "type": "energy",
  "io-type": "input",
  "energyPerTick": 40
}
```

- **划重点**：这里写的是 **每 tick 消耗多少 FE（FE/t）**，绝对不是整条配方的总电量！拿 `100` tick × `40` FE/t × 1 并行来算，跑完这一批一共花 `4000` FE。要发电就把 `io-type` 改成 `"output"` 并配上能源输出仓。
- 内部存储与结算全面支持 **64 位 `long` 超大整数**（最高 `9223372036854775807`），而且会精确到个位，不会在中间阶段被莫名砍精度。普通 FE 管道接口依然受 Minecraft 原生 `int` 限制，想走超大速率请接 Flux Networks（包括无线能源仓）或龙之研究，容量配置见[能源与特殊渲染](联动/能源与特殊渲染.md)。
- **写 KubeJS 时的精度小坑**：JavaScript 的普通 `Number` 超过 `9007199254740991`（$2^{53}-1$）之后就会开始丢精度，遇到几十亿亿级（`long` 极限附近）的精确能耗，老老实实写 JSON 整数最稳。

### Mekanism 气体

装好 Mekanism 后，配方里才能写 `gas`（一次性气体）或 `gas_pertick`（逐 tick 气体）：

```json
{
  "type": "gas_pertick",
  "io-type": "input",
  "gas": "mekanism:oxygen",
  "amount": 10
}
```

- 请务必写完整气体 ID（例如 `mekanism:oxygen`），别只写一个 `oxygen`。
- **气液互斥**：气体直接借用流体仓的气体能力侧来存，同一个流体仓里只要还有一点液体，就会拒绝再往里灌气体（反之亦然），切换前先排空！在 JEI 里会看到带动画贴图和颜色的气体罐（缺贴图时回退文字）。
- 如果你同时装了 **AE2 + Mekanism + Applied Mekanistics 1.4.3**，结构里的普通 **ME 输入/输出总线**和 **ME 机械样板供应器**都能直接帮你自动供气、回送产气、甚至推“物品+流体+气体”混合加工样板（ME 总线气体池独立 `72000 mB`），配方照样写上面的 `gas` / `gas_pertick` 就行。注意**只支持 Mekanism 气体**，浆液、灌注物和颜料不算在气体里。

### 闪电科技

如果你同时装了 **AE2 和 AE2 Lightning Tech（1.20.1 Forge 版）**，就能让机器用上高压、极高压闪电了！记得给 ME 网络通电并插好闪电存储元件，每个闪电仓占用 1 个 ME 频道。

| 电压档位 | 写进机器结构里的方块状态（`parts` / `mapping`） | 物品 ID |
|---|---|---|
| **高压（HV）** | `modular_machinery_reborn:me_lightning_input_hatch[tier=high_voltage]`<br>`modular_machinery_reborn:me_lightning_output_hatch[tier=high_voltage]` | `me_lightning_input_hatch`<br>`me_lightning_output_hatch` |
| **极高压（EHV）** | `modular_machinery_reborn:me_lightning_input_hatch[tier=extreme_high_voltage]`<br>`modular_machinery_reborn:me_lightning_output_hatch[tier=extreme_high_voltage]` | 对应 ID 后加 `_extreme` |

在工作台里可以用普通机械外壳 + 对应 ME 总线 + 过载合金合成高压仓，极高压仓再加个过载处理器。

游戏里**空手右键**仓口就能看到当前电压、本地缓存和 ME 在线状态；**潜行空手右键**输入仓还能把预取目标在 **`16 / 64 / 256（默认）/ 1024 / 4096`** 之间切换（单仓上限 `4096`，每 tick 最多与网络交换 `128` 个）。把目标调低后多余的闪电会自动退回网络；万一断网，仓口里存下的闪电也依然能救急跑完手头这批。

配方里的写法很直观——下面这段表示“开工输入 4 个高压闪电，完工产出 1 个极高压闪电”：

```json
[
  { "type": "lightning", "io-type": "input", "tier": "high_voltage", "amount": 4 },
  { "type": "lightning", "io-type": "output", "tier": "extreme_high_voltage", "amount": 1 }
]
```

- `amount` 填正整数；加上 `"perTick": true` 就变成每个加工 tick 结算。两档闪电和普通 FE 各自算账，能混在同一个配方里用。
- 如果开了高并行发现单仓吞吐不够，要么把输入仓预取目标调高，要么多摆几个同档闪电仓（可用 `selector-tag` 指定哪一组仓口）。
- KubeJS typed 写法是 `.lightningInput('high_voltage', 4).lightningOutput('extreme_high_voltage', 1)`（第三个参数传 `true` 为逐 tick，后面照样能接 `.selectorTag('coil')`）。如果想做一个“只有雷暴天才能炼的高压配方”，往下搭配环境传感器就行！

### 环境传感器

想让一台机器“只能在夜里工作”、“只能在主世界沙漠”、“必须雷雨天”、“或者必须在 Y=100 以上的高空运转”？给结构里加一块 **环境传感器**（`modular_machinery_reborn:environment_sensor`，机械外壳 + 阳光探测器 + 指南针无序合成）就可以了！普通控制器和工厂控制器都支持。

比如在字符图 `mapping` 里把放在室外的传感器标一个 `"selector-tag": "outdoor"`：

```json
{
  "S": {
    "elements": ["modular_machinery_reborn:environment_sensor"],
    "selector-tag": "outdoor"
  }
}
```

然后在配方 `requirements` 里加上这条条件（省略 `selector-tag` 则结构里任意一个传感器达标都算过）：

```json
{
  "type": "environment",
  "io-type": "input",
  "subType": "weather",
  "weather": "thundering",
  "selector-tag": "outdoor"
}
```

支持这 6 种环境检查：

| `subType` | 要配的字段 | 怎么判定通过 |
|---|---|---|
| `altitude` | `"begin": 100, "end": 200` | 传感器方块所在的 Y 坐标（含两端） |
| `time` | `"begin": 13000, "end": 1000` | 世界日周期 tick（`0～23999`，`0` 为早上 6 点）。起点 > 终点时自动跨过零点 |
| `biome` | `"biomes": ["minecraft:plains", "#minecraft:is_forest"]` | 传感器位置属于列表中任一生物群系 ID 或群系标签（旧版的 `biomeType` 请迁移到这个数组里） |
| `dimension` | `"dimensions": ["minecraft:overworld"]` | 所在维度 ID（对应关系：`-1`=`the_nether`、`0`=`overworld`、`1`=`the_end`） |
| `weather` | `"weather": "thundering"` | `sunny` 晴天、`raining` 降雨、`snowing` 可降雪的雨雪天、`thundering` 雷雨（注意雷雨时通常也同时满足降雨） |
| `moonphase` | `"moonphases": [0, 4]` | **仅夜间有效**，且月相命中列表中任一编号（`0`～`7`，`0` 为满月、`4` 为新月） |

同一条配方写多个条件时必须**全部满足**；每条条件都会占用一个匹配的传感器。开工前没过不会扣材料，加工途中条件突然不满足了也不会白扣本 tick 资源（进度按 `failure-action` 或 `cancelIfPerTickFails` 处理）。JEI 里把鼠标悬停在环境图标上也能清楚看到条件说明。

KubeJS typed 写法：`.environment({ subType: 'weather', weather: 'thundering' }).selectorTag('outdoor')`（编辑器里也可以切到「原文」页直接写）。

---

## 四、备选原料、催化剂、NBT 与端口选择

### 备选输入组：消费其中一项

想实现“放 1 个煤炭 **或者** 2 个木炭都能开工”？用 `ingredient_array_input`：

```json
{
  "type": "ingredient_array_input",
  "io-type": "input",
  "items": [
    { "item": "minecraft:coal", "amount": 1 },
    { "item": "minecraft:charcoal", "amount": 2 }
  ],
  "chance": 1.0
}
```

- 它的意思是“从备选列表里挑一个凑够了的方案整份扣掉”，不会两个一起扣，也不会把“半个煤 + 1 个木炭”凑成一份。
- 条目里也可以写 `#forge:...` 标签；条目里没写 `amount` 时默认继承需求层的 `amount`（再缺省为 `1`）。注意 `chance` 和 `nbt` 写在需求层，别塞进 `items` 里面；并且目前只支持输入。

### 催化剂：可选材料与本次增益

催化剂的精髓在于：**“有它更好（给加速/增产/省电 Buff），没有它机器也照样能开工！”**

```json
{
  "type": "catalyst",
  "io-type": "input",
  "items": [ { "item": "minecraft:diamond", "amount": 1 } ],
  "chance": 0.5,
  "modifiers": [
    { "target": "duration", "io": "input", "operation": 1, "multiplier": 0.5 }
  ],
  "tooltip": ["使用钻石时，加工时间减半；50% 概率消耗钻石"]
}
```

几个必须搞明白的细节：
- 催化剂默认**不随并行放大**；增益在开工瞬间锁死，跑完这批才结束。
- **共享支付防白嫖规则**：如果一条配方普通输入就要 1 颗钻石，催化剂又想用 1 颗钻石，那输入仓里必须至少有 **2 颗**钻石，才能既开工又拿催化剂 Buff——**休想拿同一颗钻石既当原料又兼职白嫖催化剂！** 要是你写了多条互斥催化剂，会按配方里出现的顺序去抢材料。
- **`chance: 0` 的意思**：依然要求仓口里确实摆着这颗钻石能被选中，只是 0% 消耗掉它，**并不是“仓口空着也能白领加速”**。

### NBT 条件

实际物品的真 NBT 永远由服务端决定，而 `nbt-display` 只用来改 JEI/预览里给玩家看的样子。

```json
{
  "type": "item",
  "io-type": "input",
  "item": "minecraft:diamond",
  "amount": 1,
  "nbt": { "charge": ">=1000" },
  "nbt-display": { "charge": "1000" }
}
```

- **别拿普通钻石去测上面那条**：普通钻石根本没有 `charge` 这个标签，必须找真的带 NBT 的物品（可以拿在手上敲 `/mm-hand` 查看）。
- 模板里的数字用**字符串**表示并严格区分 NBT 类型（比如 `"1000"` 匹配 int，`"1000L"` 匹配 long）。千万别把 `">=1000"` 这种输入比较表达式写进输出的 `nbt` 里当生成值！
- 手写 JSON 如果要加 `nbt-display`，记得同级必须带一个 `nbt`（哪怕只是 `{}`），不然单独写 `nbt-display` 不生效（用 KubeJS 的 `.previewNBT()` 会自动帮你补好空模板）。
- 想做“消耗 5 点工具耐久”，不用找旧版 `item_durability` 了，直接在 `.itemInput(...)` 后面接 `.consumeDurability()` 就行，详见[高级脚本指南](进阶/高级脚本指南.md)。三类 NBT 的完整对比见[进阶结构示例](进阶/进阶结构示例.md)。

### 只访问指定端口

有时候一台大机器左右两边都有输入仓，你偏偏想规定“A 原料只能从左边进，B 原料只能从右边进”，给结构里的那个仓口加上 `"selector-tag": "feed_a"`，再给对应的配方需求加上同样的 `"selector-tag": "feed_a"` 就完事了！
- 再次分清：`#forge:ingots/iron` 是挑**什么物品**，`"selector-tag"` 是挑**哪个位置的结构方块**，两码事。
- 如果还开启了工厂输入组，一个组必须能独立凑齐自己的需求，不会跨组拼料。排错时可以先暂时去掉标签跑通再加回来。

### 延迟扣料不会被缩短时长跳过

如果你希望某条一次性原料/产出在加工跑到一半（比如第 80 tick）才触发，可以在需求里写 `"trigger-time": 80`（或 KubeJS `.triggerTime(80)`）。
- 就算你给机器加了加速升级把 100 tick 缩短成 50 tick，触发点也会按比例自动缩成第 40 tick；哪怕脚本直接跳进度或提前完工，漏掉还没扣的延迟需求也会被老老实实补结算，不会让你卡掉扣料。
- 注意：**不能**把延迟触发加在能源或逐 tick 需求上；另外 `trigger-repeatable` / `.triggerRepeatable(true)` 的意思是“如果进度倒退后再次经过这个刻度，允许再触发一次”，不是“每 N tick 循环扣一次”。边界说明见[高级脚本指南](进阶/高级脚本指南.md)与[时序修复记录](归档/版本记录/修复记录-0.118.1.md)。

---

## 五、修改器、并行和机器数值模式

### 修改器的字段

无论是写在机器结构 `modifiers` 里、写在升级总线定义里、还是写在催化剂里，一条修改器长这样：

```json
{
  "target": "item",
  "io": "output",
  "operation": 1,
  "multiplier": 2.0,
  "affectChance": false
}
```

| 字段 | 怎么填 |
|---|---|
| `target` | `item`、`fluid`、`energy`、`lightning`、`duration`、`*`（气体走 `*` 或兼容层目标） |
| `io` | `input` 或 `output`（也认 `in`/`out`，目前 JSON 不支持写 `*`） |
| `operation` | `0` 是**加法**，`1` 是**乘法** |
| `multiplier` | 要加或要乘的数 |
| `affectChance` | `true` 改的是概率，`false` 改的是数量/时长等数值 |

记住公式：**`(原值 + 所有加法之和) × 所有乘法之积`**，算完后按资源规则取整或限幅。
> **最常写反的一点**：想让加工时间**减半（速度翻倍）**，要对 `duration` 乘 **`0.5`**！千万别写成 `2.0`，否则机器直接慢一倍！另外，默认缩短时间不会自动拉高每 tick 能耗（跑得快总电费还跟着变少了），想按“总耗能不变、缩短时间就等比提高 FE/t”来算，去配置文件开 `general.enable-duration-multiplier`。

下面是一个放在**机器 JSON 根对象**里的结构修改器片段——“机器正上方 `(0, 1, 0)` 摆了金块时，物品产量翻倍”：

```json
{
  "modifiers": [
    {
      "x": 0, "y": 1, "z": 0,
      "elements": "minecraft:gold_block",
      "description": "上方放金块时，物品输出翻倍",
      "modifier": { "target": "item", "io": "output", "operation": 1, "multiplier": 2.0 }
    }
  ]
}
```

提示：如果那个坐标同时也在机器的固定结构里，记得在固定结构 `parts` 或 `mapping` 的候选数组里也允许 `minecraft:gold_block`；需要多方块联动判断的复杂条件改用 `multi-block-modifiers`。升级总线玩法见[升级示例](../examples/pack-author/README.md)。

### 并行参数怎样配合

到底一次能跑出几并行？引擎会取所有约束里的**最小值**：
1. 机器根字段 `parallelizable: true`（没开就是 1）；
2. `internal-parallelism` + 结构中并行控制器的贡献，封顶不超过机器的 `max-parallelism`；
3. 配方自己写的 `max-parallelism`；
4. **此刻仓库里真的有几份料、电量够供几份、输出仓装得下几份**。

比如机器上限 64、配方上限 8，结果仓里只够 3 份料、电只够 2 份，那这批实际就只会跑 `2` 并行（标记 `parallelize-unaffected: true` 的需求保持 1 份不变）。工厂线程每次新开或续单都会实时重算，不继承上一批的并行。

### 数值接口

想让一台机器根据玩家在控制器面板里手动调的数字（比如“模式 0 / 1 / 2”）走不同配方？在机器根对象里声明一个接口：

```json
{
  "smart-interfaces": [ { "type": "mode", "default": 0, "priority": 1000 } ]
}
```

然后在配方的 `requirements` 里要求它等于 `2`（也可以写 `"minValue"` 和 `"maxValue"` 限定范围，含两端）：

```json
{
  "type": "interface_number_input",
  "io-type": "input",
  "interface": "mode",
  "value": 2
}
```

1.20.1 里已经把智能数据接口**直接做进了控制器界面**，不用再单独摆个实体方块。注意只支持有限浮点数，不支持字符串，且需求里 `type` 写死为 `interface_number_input`，接口名字写在 `interface` 字段里。

---

## 六、KubeJS 方法速查和机器字段

### 配方方法链（接在 `event.recipes.modular_machinery_reborn.machine('机器 ID')` 后）

| 方法 | 干嘛的 |
|---|---|
| `.time(ticks)` / `.parallelism(max)` / `.priority(n)` | 时长、配方并行上限、优先级 |
| `.registryName(name)` / `.machines(id...)` | 名称；覆盖为多台机器共用 |
| `.itemInput(id, amount)` / `.itemOutput(id, amount)` | 固定数量物品输入/输出 |
| `.itemOutput(id, min, max, chance)` | 物品范围随机产出 |
| `.fluidInput(id, amount[, perTick])` / `.fluidOutput(...)` | 一次性或逐 tick 流体 |
| `.energyInput(perTick)` / `.energyOutput(perTick)` | 每 tick 能源（FE/t） |
| `.gasInput(id, amount)` / `.gasOutput(id, amount)` / `.gasPerTick(id, amount, io)` | Mekanism 气体 |
| `.environment({ subType, ...fields })` | [环境传感器条件](#环境传感器)（可接 `.selectorTag(tag)`） |
| `.lightningInput(tier, amount[, perTick])` / `.lightningOutput(...)` | [两档闪电需求](#闪电科技)（可接 `.selectorTag(tag)`） |
| `.fuelInput(burnTicks)` / `.ingredientArray(entries)` / `.smartInterface(type, value)` | 燃料燃烧时间、备选原料组、数值接口 |
| `.chance(n)` / `.nbt(obj)` / `.previewNBT(obj)` / `.selectorTag(tag)` / `.parallelizeUnaffected(bool)` | 修饰**最近一条**需求 |
| `.itemChecker(fn)` / `.itemModifier(fn)` / `.consumeDurability()` / `.triggerTime(tick)` | 物品脚本检查/改写、扣耐久、延迟触发 |
| `.tooltip(text...)` / `.requirementTooltip(text)` / `.on(event, fn)` | 配方/需求说明文字、配方专属回调 |
| `.adapter(id)` / `.adapterModifiers(array)` | 配方适配器声明与倍率调整 |
| `.catalyst(id, amount[, chance])` | 新建一组催化剂 |
| `.catalystEntry(id, amount)` | 给最近一组催化剂加备选原料 |
| `.catalystChance(chance)` / `.catalystModifier(target, io, op, val)` / `.catalystTooltip(text)` | 修饰最近一组催化剂 |
| `.requirement(jsonObject)` | 万能兜底：直接塞一段原始需求 JSON |
| `.cancelIfPerTickFails([bool])` | 省略参数时默认为 `true` |
| `.startCommand(cmd[, interval])` / `.processingCommand(...)` / `.finishCommand(...)` | 添加三阶段命令 |
| `.id('namespace:path')` | 指定这条 KubeJS 配方的真实资源 ID |

> 提示：配方说明的方法名是 **`.tooltip()`**，别顺手写成 `.tooltips()`。遇到极少数 typed API 没列出来的冷门需求，用 `.requirement({...})` 直接贴原生需求对象即可，比如：

```js
ServerEvents.recipes(event => {
  event.recipes.modular_machinery_reborn.machine('tutorial:stone_processor')
    .time(100)
    .energyInput(20)
    .itemOutput('minecraft:stone', 1)
    .requirement({
      type: 'ingredient_array_input',
      'io-type': 'input',
      items: [
        { item: 'minecraft:cobblestone', amount: 1 },
        { item: 'minecraft:cobbled_deepslate', amount: 1 }
      ]
    })
    .id('tutorial:stone_from_either')
})
```

### 机器方法链（写在 `MachineRegistryEvents.registry` 里，末尾别漏 `.register()`）

| 对应的 JSON 根字段 | KubeJS 机器构建器方法 |
|---|---|
| `localizedname` / `prefix` | `.localizedName(text)` / `.prefix(text)` |
| `parts` | `.part(x, y, z, ...elements)` 或 `.parts(xs, ys, zs, ...elements)` |
| `pattern` / `mapping` | `.field('pattern', layers).field('mapping', mapping)` |
| `failure-action` / `requires-blueprint` | `.failureAction(value)` / `.requiresBlueprint(boolean)` |
| `parallelizable` / `max-parallelism` / `internal-parallelism` | `.parallelizable(boolean)` / `.maxParallelism(n)` / `.internalParallelism(n)` |
| `has-factory` / `factory-only` / `max-threads` | `.hasFactory(boolean)` / `.factoryOnly(boolean)` / `.maxThreads(n)` |
| `core-threads` | `.coreThread(name, ...recipeIds)` |
| `modifiers` | `.modifier(x, y, z, element, modifier[, description])` |
| `multi-block-modifiers` | `.multiBlockModifier(entry)` |
| `smart-interfaces` | `.smartInterface(type, defaultValue, priority[, extra])` |
| `geo-model` | `.geoModel(model, texture[, animation, idle, working])` |
| `color` / `hide-components-when-formed` | `.color(rgb)` / `.hideComponentsWhenFormed(boolean)` |
| `dynamic-patterns` / `controller-bounding-box` | `.dynamicPattern(object)` / `.controllerBoundingBox(array)` |

下面演示用 KubeJS 写一台带字符结构图的机器（西侧石头、控制器下方铁块）：

```js
MachineRegistryEvents.registry(event => {
  event.machine('tutorial:character_demo')
    .requiresBlueprint(false)
    .field('pattern', [['S', '0'], ['_', 'I']])
    .field('mapping', { S: 'minecraft:stone', I: 'minecraft:iron_block' })
    .register()
})
```

`field(key, value)` 可以用来补写任意根字段（照样经过 schema 校验）。另外记住：KubeJS 机器比数据包优先，但如果你删了某段脚本再去 `/reload`，那台机器就会立刻下线不会残留。

---

## 七、配方适配器：导入现成配方

不想一条一条手抄原版熔炉的几百个烧炼配方，或者想把 A 机器的所有配方顺便打个八折搬到高级版 B 机器上？**配方适配器（Recipe Adapter）**就是干这个的！目前内置了**原版熔炉**和**机器间配方复用**两个入口（暂未集成 IC2、GT、匠魂等第三方模组适配器）。

### 熔炉导入声明

放进 `data/tutorial/recipes/import_smelting.json`（前提是 `tutorial:stone_processor` 已经定义好了）：

```json
{
  "type": "modular_machinery_reborn:machine",
  "machine": "tutorial:stone_processor",
  "adapter": "minecraft:furnace",
  "modifiers": [
    { "target": "duration", "io": "input", "operation": 1, "multiplier": 0.5 }
  ]
}
```

它会在 `/reload` 时自动扫描当前所有原版熔炉烧炼配方并生成机器配方（基础默认 **`120 tick、20 FE/t`**，上面乘了 `0.5` 就会变成 `60 tick`，不会沿用原熔炉自己的烧炼时间，也不会产生经验或烧燃料）。做实验测试时如果跟手写的圆石配方撞了，先移走手写的那份方便对比结果。

### 复用另一台机器的配方

```json
{
  "type": "modular_machinery_reborn:machine",
  "machine": "tutorial:advanced_processor",
  "adapter": "tutorial:stone_processor",
  "modifiers": [
    { "target": "energy", "io": "input", "operation": 1, "multiplier": 2.0 }
  ]
}
```

这里 **`machine` 是目标新机器，`adapter` 是配方来源老机器**，方向别写反（`adapter` 记得写完整命名空间，免得裸名跑去 `minecraft:` 下面找）。复用会完整保留来源配方的脚本检查、延迟触发、耐久/燃料、选择标签与 NBT 设置。

> **适配器声明的两点注意**：声明本身会在加载尾段被生成出来的配方替换掉；并且**适配器声明里额外手写的 `requirements` 不会被应用**（日志会给警告），需要额外扣料请直接单独写普通配方。另外如果生成的配方 ID 跟现有配方撞车了，本轮回注会被整批拒绝并打印详细冲突 ID，方便你修正后再重载。

---

## 八、命令与机器事件

想让机器在开工/完工时放点音效、喊句话，或者根据天气/自定义数据做复杂判断？简单指令用**配方阶段命令**，复杂逻辑上 **KubeJS `MachineLifecycleEvents`**。

### 配方阶段命令（写在配方根对象里）

```json
{
  "startCommands": ["say processor started"],
  "processingCommands": [ { "command": "say processor running", "interval": 20 } ],
  "finishCommands": ["say processor finished"]
}
```

命令在服务端以权限 2、控制器所在坐标执行（别加开头的 `/`）。`processingCommands` 的 `interval` 按 `tick % N == 0` 触发（省略或 `0` 表示每 tick 都跑，注意别全服每 tick 刷屏 `say`！）。命令执行成败不会阻止配方继续跑。

### KubeJS 生命周期事件

```js
MachineLifecycleEvents.recipeStart(event => {
  if (String(event.machine) === 'tutorial:stone_processor') {
    console.info('圆石加工机开始配方：' + event.recipe)
  }
})
```

| 事件名 | 什么时候触发 / 能干什么 |
|---|---|
| `structureFormed` / `structureUpdated` | 机器刚成型 / 结构有变动复查时（带机器 ID、坐标） |
| `machineTick` | 控制器每个游戏 tick 的 `START` / `END` |
| `recipeCheck` | 开工检查（普通和工厂均触发，在扣料之前！），可下调 `parallelism` 或 `setFailed(reason)` 否决 |
| `recipeStart` / `recipeFinish` | 开工扣料成功后 / 产物放进仓口后 |
| `recipeTick` | 加工每 tick 的 `START` / `END`，可 `cancel()`（注意 START 拦住不扣本 tick 资源，END 时已扣完只拦进度） |
| `recipeFailure` | 运行中失败时（含失败原因与 `destructRecipe`） |
| `factoryRecipeStart` / `Tick` / `Finish` / `Failure` | **工厂控制器专用事件**，多带一个 `thread` 编号 |
| `resultChance` | 产物概率掷点前，可改随机种子或替换 `random` |
| `smartInterfaceUpdate` | 玩家在界面成功修改控制器数值接口时 |

> **工厂踩坑提醒**：工厂机器的配方会走 **`factoryRecipeStart` 等工厂专属事件**，可别只监听了 `recipeStart` 就以为管住了全宇宙！更多关于 `event.controller.customData`、运行时修改器、升级回调及客户端界面/模型事件，请移步[高级脚本指南](进阶/高级脚本指南.md)与[客户端脚本指南](进阶/客户端脚本指南.md)（Java 附属开发者看[事件 API](开发/事件API.md)）。

---

## 九、常见错误与验收清单

写完配方卡住不动时，十有八九踩中了下面这几条之一：

| 常见坑 | 怎么修 |
|---|---|
| 写了配方但游戏里根本找不到 | 先确认机器本身已经定义且加载成功，配方 `machine` 必须一字不差等于机器的 `registryname` |
| 改了 `registryName` 却发现配方 ID 没变 | JSON 配方 ID 看**文件路径**，KubeJS 看 **`.id(...)`**，`registryName` 不改资源 ID |
| 在输入物品里写了 `minAmount` / `maxAmount` | 随机范围只给**输出**用，输入数量必须是确定的正整数 |
| 直接拿 1.12.2 的 CraftTweaker 方法名硬往 KubeJS 里写 | 按第六节现在的 typed 方法名写，缺的字段走 `.requirement(...)` 或 raw JSON |
| 同一份材料既当普通输入又当催化剂 | 共享预留规则不允许“一鱼两吃”，输入仓里得放两份材料，或者接受这次没有催化剂加成 |
| 加了 `tooltips` 以为改了实际耗量/概率 | `tooltips` 只是给玩家看的文字说明，数值看 `requirements` 和 `modifiers` |
| 日志没报错但机器死活不开工 | 站到控制器旁敲 `/mm-diagnose`，重点排查：结构朝向、仓口种类、输入组/`selector-tag`、FE/t 速率、输出仓剩余空间 |

### 个人推荐的“稳健上线四步走”
每次新增复杂配方前，别一股脑把十个高级特性全糊上去：
1. 先拿最基础的“定额输入 → 定额输出 + 固定 FE/t”跑通一次；
2. 记下预期消耗与时间，再一项项加概率、催化剂、标签、适配器或事件；
3. 跑完后顺手测试一次 `/reload`、退出重进存档、以及故意把输出仓塞满看它会不会卡住不丢料；
4. 确认数值和日志都干净，再放进正式包里！

---

<a name="布尔和智能接口数值"></a>

<a name="气体资源身份"></a>

<a name="能源速率必填"></a>

<a name="资源名称校验"></a>

<details>
<summary>给进阶作者：关于资源 ID、能源精度与布尔字段的严格校验规则</summary>

1. **资源名称校验**：流体需求必须指向已注册且非空的流体（拼错或 `minecraft:empty` 会在加载时直接拒绝）；升级物品也不能是 `minecraft:air`；气体建议始终写完整 ID（如 `mekanism:oxygen`），裸名不会自动补全 `mekanism:` 命名空间。
2. **能源速率必填**：JSON 的 `energy` 需求必须写区分大小写的 `energyPerTick`，且值必须是 `0～9223372036854775807` 内的精确整数（不写或拼成 `energyPertick` 会直接拒绝，不再默许免费加工）。typed KubeJS 的 `.energyInput()` / `.energyOutput()` 要求正数。
3. **布尔与智能接口数值**：`requires-blueprint`、`perTick` 必须写标准 JSON 布尔 `true`/`false`（不能加引号或写 `1`/`0`）；智能接口默认值与需求值必须为有限 float。

</details>

[回到字段速查](#按问题查字段) · [进阶脚本：高级回调与运行时控制](进阶/高级脚本指南.md) · [发布前检查清单](已知限制.md#发布前检查)
