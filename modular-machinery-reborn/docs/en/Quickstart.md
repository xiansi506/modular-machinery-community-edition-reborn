# Build your first machine

[Documentation](README.md) · [中文教程](../使用说明.md)

Use a test instance with Minecraft 1.20.1, Forge, Java 17 and MMCER. Create a creative world with commands enabled. These files apply to every world in this instance.

## Define the machine

Open `config/modular_machinery_reborn/` in the game directory. Create `machinery/` and `recipes/` if needed. Save [stone_processor.json](../../examples/docs-quickstart/no-fe/data/tutorial/machinery/stone_processor.json) in `machinery/`. The controller is the origin. West is x = −1 and east is x = 1.

Run `/reload` and `/mm-get_blueprint tutorial:stone_processor`. Right-click the blueprint to preview the layout.

## Add the recipe

Save [stone.json](../../examples/docs-quickstart/no-fe/data/tutorial/recipes/stone.json) in `recipes/`. Its `machine` field matches the machine ID. In this directory the recipe ID is `modular_machinery_reborn:stone`. Run `/reload` and `/mm-syntax`.

## Build and run one batch

Stand north of the intended controller position and face south to place the generic machine controller. Its front should point north. Place the two hatches at the same height, touching the controller. Medium hatches work.

```text
                         North ↑
West (−X)  [Item Input] [Controller] [Item Output]  East (+X)
                         South ↓
```

Check that the controller recognizes `tutorial:stone_processor`. Leave the output empty, keep the controller free of redstone power and insert **1 cobblestone** into the input. After **100 ticks** (5 seconds at 20 TPS), collect **1 stone**.

## Make your first change

Wait for the current batch to finish. Change `recipeTime` in `recipes/stone.json` from 100 to 40 and run `/reload`. One cobblestone now takes about two seconds. Restore 100 before the energy exercise.

## If the machine stays idle

| Symptom | Check first |
|---|---|
| Machine missing | Check the instance configuration directory. Read `logs/latest.log` for JSON errors. |
| Blueprint command fails | Check the exact machine ID and look for duplicate definitions or missing mods. Run `/mm-syntax`. |
| Controller does not form | Stand next to it and run `/mm-diagnose`. Confirm the reported coordinates. The command picks a nearby controller by distance. Compare facing and hatch positions with the blueprint. |
| Waiting for power | Restore the required FE per tick. Under the default pause policy, the current job resumes without new ingredients. |
| Waiting at 99% | Free space for all outputs and verify end conditions. Jade excludes jobs blocked at settlement from factory energy demand. Other jobs may still run. |
| Missing or changed recipe after loading | Restore the original definition under the indicated ID and run `/reload`. A factory waits for all saved jobs to match. |
| Old job cannot be verified | Finish it on a backup using the original version, then upgrade a fresh copy. |
| Machine forms but produces nothing | Set recipe selection to automatic, remove redstone power, make room in the output, and check which input and energy the installed recipe needs. |

Empty fluid, gas and energy buffers before breaking a hatch. They do not turn into item drops. Reopen the menu after replacing a hatch.

After lowering FE, mana or Ember capacity, the hatch retains its balance. Drain it below the new limit before supplying more. When testing automation, include machine buffers, pipes and network storage in the total. Compare before and after a full restart.

## Add power or use scripts

Compare your two files with the [machine](../../examples/docs-quickstart/datapack/data/tutorial/machinery/stone_processor.json) and [recipe](../../examples/docs-quickstart/datapack/data/tutorial/recipes/stone.json) examples. Add the energy input hatch to `parts` and the energy input to `requirements`. Reload, place the hatch below the controller and supply 20 FE/t for 100 ticks (2,000 FE).

The [KubeJS script](../../examples/docs-quickstart/kubejs/mm_quickstart.js) defines both the machine and recipe. Use it only after moving the original definitions outside their loading directories.

For a dedicated controller block, keep your complete definition and add [this declaration](../../examples/docs-quickstart/claims/stone_processor.json) to `config/modular_machinery_reborn/machinery/` on both sides. Restart both for block registration. For a new design, use the [structure tool](Construct-tool.md) and [recipe editor](Visual-recipe-editor.md). Install their exports before reloading.
