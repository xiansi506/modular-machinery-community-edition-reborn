# Build your first machine

[English guides](README.md) · [中文教程](../使用说明.md#先做出第一块石头) · [Example files](../../examples/docs-quickstart/)

**MMCER 0.128.0 · Minecraft 1.20.1 · Forge · Java 17 · protocol 14**

Start with one cobblestone and three blocks. This example needs only MMCER. You can add power, JEI or KubeJS later. Use a creative test world with command permission level 2. On a dedicated server, install the same mod version on both sides and put the data pack in the server’s active world.

## Install the data pack

1. Download the repository source. Find [no-fe](../../examples/docs-quickstart/no-fe/) under `modular-machinery-reborn/examples/docs-quickstart/`. Copy that entire folder into `<world>/datapacks/`. For single player, look under `saves/<world>/` in your instance.
2. Check the tree below. In particular, `pack.mcmeta` must sit directly inside `no-fe/`.
3. Run `/reload` and `/datapack list enabled`. Look for `file/no-fe`. Run `/mm-get_blueprint tutorial:stone_processor` and right-click the blueprint to preview the structure. You can form this machine without inserting a blueprint.

```text
<world>/datapacks/no-fe/
├── pack.mcmeta
└── data/tutorial/
    ├── machinery/stone_processor.json
    └── recipes/stone.json
```

## Build and run one batch

Stand north of the intended controller position and face south to place the generic machine controller. Its front should point north. Place the two hatches at the same height, touching the controller. Medium hatches work.

```text
                         North ↑
West (−X)  [Item Input] [Controller] [Item Output]  East (+X)
                         South ↓
```

Check that the controller recognizes `tutorial:stone_processor`. Leave the output empty, keep the controller free of redstone power and insert **1 cobblestone** into the input. After **100 ticks** (5 seconds at 20 TPS), collect **1 stone**.

## Make your first change

The [machine file](../../examples/docs-quickstart/no-fe/data/tutorial/machinery/stone_processor.json) defines the structure. Its `registryname` must match `machine` in the [recipe file](../../examples/docs-quickstart/no-fe/data/tutorial/recipes/stone.json). The recipe’s own ID, `tutorial:stone`, comes from its data pack path.

In your installed `recipes/stone.json`, change `"recipeTime": 100` to `"recipeTime": 40`. Let any active batch finish, run `/reload`, then insert one more cobblestone. The new batch should finish in about **2 seconds**. To add a second recipe, copy that file to `recipes/sand.json`, change `registryName` to `sand` and change the two items to `minecraft:sand` and `minecraft:glass`. Keep the same `machine`. Reload and test with sand.

## If the machine stays idle

| Symptom | Check first |
|---|---|
| Pack missing | Check the world path and folder depth. Read `logs/latest.log` for JSON errors. |
| Pack enabled but blueprint command fails | Check the exact machine ID and look for duplicate definitions or missing mods. Run `/mm-syntax`. |
| Controller does not form | Stand next to it and run `/mm-diagnose`. Confirm the reported coordinates. The command picks a nearby controller by distance. Compare facing and hatch positions with the blueprint. |
| Machine forms but produces nothing | Set recipe selection to automatic, remove redstone power, make room in the output, and check which input and energy the installed recipe needs. |

## Add power or use scripts

These variants reuse both IDs. Finish the current batch and move the previous pack or script out of its loading directory before switching. Install **one** variant and run `/reload`.

- **Powered JSON** — Copy [datapack](../../examples/docs-quickstart/datapack/) to `<world>/datapacks/mm_quickstart/`. For a [character layout](Introduction.md#character-patterns-for-machine-json), replace just `data/tutorial/machinery/stone_processor.json` with the [pattern file](../../examples/docs-quickstart/pattern/stone_processor.json).
- **Powered KubeJS** — Install KubeJS 6 and its dependencies. Copy [mm_quickstart.js](../../examples/docs-quickstart/kubejs/mm_quickstart.js) into `<instance>/kubejs/server_scripts/`.

Both powered variants need an energy input hatch directly **below** the controller. Supply 20 FE/t for 100 ticks, or 2,000 FE per unmodified craft.

For a dedicated controller block, keep your complete definition and add [this declaration](../../examples/docs-quickstart/claims/stone_processor.json) to `config/modular_machinery_reborn/machinery/` on both sides. Restart both for block registration. For a new design, use the [structure tool](Construct-tool.md) and [recipe editor](Visual-recipe-editor.md). Install their exports before reloading.
