# MMCER introduction

**Modular Machinery: Community Edition Reborn · 0.125.0 · Minecraft 1.20.1 / Forge / Java 17 · protocol 14**

Turn your own structures into processing machines. Define machines and recipes with JSON or KubeJS, then add resource ports, parallel processing, factory threads and upgrades. The mod does not bundle machine definitions or processing recipes; optional examples are provided separately.

## Main features

- **Character patterns** define a fixed structure with `pattern` and `mapping`. Coordinate-based `parts` are also supported.
- **Structure authoring:** block states, NBT, alternative materials, component tags, dynamic sections and dedicated machine/factory controllers. The structure tool exports complete JSON/KubeJS definitions. Selection gestures remain unchanged; export settings are simpler.
- **Standalone Recipe Editor item:** right-click to open, or use on a controller to select its machine. The simple canvas supports input/output slots, localized-name search, JEI drops, amount scrolling, seconds and FE/t. Advanced forms, NBT, parallel limits, source editing and KubeJS exports remain available. Version 0.123.1 reserves room for the right-side JEI list.
- **Resources and processing:** items, fluids, long energy, Mekanism gases, Botania mana, Nature’s Aura, Blood Magic 3 LP/Will, PneumaticCraft air and Embers Rekindled Ember; probabilities, output ranges, catalysts and modifiers.
- **JEI resource gauges.** Botania mana uses a short blue bar with exact rate and base batch total on hover. Nature’s Aura has its own green bar.
- **Controller recipe lock.** Set a regular or factory controller to run one recipe and save the selection with the controller. Paid batches finish as usual. Hover over the lock to see why the next batch is waiting.
- **Automation and scripting:** unified ME buses, the **ME Machinery Pattern Provider** and **ME Machinery Pattern Mirror Image**, factory/core threads, upgrades, input groups, lifecycle callbacks, persistent script state and client GUI/model/animation hooks. ME gas requires AE2, Mekanism and Applied Mekanistics.
- **Energy and visuals:** eight tiers of wireless input/output hatches join Flux Networks directly, using its native network selection and permissions. Draconic Evolution OP/long interfaces, Jade energy views, JEI multiblock previews, blueprints, world ghosts and GeckoLib material effects are supported.

Install integrations and their own dependencies as needed; see the [project integration list](../../../README.md). Other recipe adapters, energy backends and magic systems were not added in this update. New wireless textures remain a design only.

## Character patterns for machine JSON

Choose `parts` or `pattern` with `mapping` for the fixed structure of a machine. This example places stone to the west of its controller and an iron block directly below it.

```json
{
  "registryname": "example:character_machine",
  "pattern": [["S", "0"], ["_", "I"]],
  "mapping": {"S": "minecraft:stone", "I": "minecraft:iron_block"}
}
```

List layers from top to bottom. Within each rectangular layer, rows run west to east and characters in a row run north to south with the controller facing north. Use `0` once for the controller origin. An underscore skips a cell and a space requires `minecraft:air`. Mapping entries accept block descriptors, variable names, arrays of alternatives, or the usual part rules such as `elements`, `selector-tag` and `nbt`.

Data packs and config-directory machine JSON use the same rules. KubeJS machine definitions can set both fields with `.field()`. Repeated dynamic sections use their own `parts` and `parts-end` fields.

To try the cobblestone processor with a character layout, replace `data/tutorial/machinery/stone_processor.json` in the installed example pack with the character version of the file. Use `/mm-syntax` to check the definition and `/reload` to apply it. [Quickstart pack](../../examples/docs-quickstart/README.md) · [Replacement JSON](../../examples/docs-quickstart/pattern/stone_processor.json) · [KubeJS example](../KJS-配方指南.md#六kubejs-方法速查和机器字段)

## Usage and validation

After forming the machine, click **R** below the blueprint slot. Search by recipe name, result item or ID. **R\*** indicates a saved lock. Choose **Select recipes automatically** to restore automatic dispatch. A removed recipe ID stays locked until restored or changed. Factory core threads still follow their configured recipe filters.

Creator tools require creative mode and permission level 2. They export server files; install them manually and reload. New registered controllers require a restart. Update both client and server, back up worlds and finish in-flight crafts before upgrading.

Production builds and scoped offline regressions passed. Live GUI rendering, JEI interaction, full optional-mod combinations, world reloads and multiplayer still require in-game acceptance. Old CraftTweaker/ZenScript APIs do not run directly. See [usage notes and limitations](../已知限制.md) for supported contracts and migration boundaries.

[Structure tool](Construct-tool.md) · [Recipe Editor](Visual-recipe-editor.md) · [Energy](Energy-and-special-rendering.md) · [Documentation](README.md) · [中文](../简介.md).
